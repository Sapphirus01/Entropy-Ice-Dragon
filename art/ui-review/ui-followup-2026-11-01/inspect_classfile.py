"""Read-only JVM class inspection using Python's standard library, without Java.

Usage: python inspect_classfile.py artifact.jar package/ClassName --method render
Optional --match REGEX filters resolved constant-pool instruction references.
The tool prints class member declarations and bytecode offsets of references.
It does not write files, load classes, execute bytecode, or invoke Java.
"""

import argparse
import json
import re
import struct
import zipfile


class ClassFile:
    def __init__(self, data):
        self.data = data
        self.pos = 8
        self.pool = [None] * self.u2()
        index = 1
        while index < len(self.pool):
            tag = self.u1()
            if tag == 1:
                size = self.u2()
                entry = self.take(size).decode('utf-8', errors='replace')
            elif tag in (3, 4):
                entry = (tag, self.take(4).hex())
            elif tag in (5, 6):
                entry = (tag, self.take(8).hex())
            elif tag in (7, 8, 16, 19, 20):
                entry = (tag, self.u2())
            elif tag in (9, 10, 11, 12, 17, 18):
                entry = (tag, self.u2(), self.u2())
            elif tag == 15:
                entry = (tag, self.u1(), self.u2())
            else:
                raise ValueError('Unsupported constant-pool tag ' + str(tag))
            self.pool[index] = entry
            index += 2 if tag in (5, 6) else 1
        self.access, self.this_class, self.super_class = self.u2(), self.u2(), self.u2()
        self.interfaces = [self.u2() for _ in range(self.u2())]
        self.fields = self.members()
        self.methods = self.members()
        self.attributes = self.attrs()

    def take(self, size):
        result = self.data[self.pos:self.pos + size]
        self.pos += size
        return result

    def u1(self):
        return self.take(1)[0]

    def u2(self):
        return struct.unpack('>H', self.take(2))[0]

    def u4(self):
        return struct.unpack('>I', self.take(4))[0]

    def attrs(self):
        result = {}
        for _ in range(self.u2()):
            name = self.pool[self.u2()]
            result[name] = self.take(self.u4())
        return result

    def members(self):
        result = []
        for _ in range(self.u2()):
            access, name, descriptor = self.u2(), self.pool[self.u2()], self.pool[self.u2()]
            result.append((access, name, descriptor, self.attrs()))
        return result

    def resolve(self, index):
        value = self.pool[index]
        if isinstance(value, str) or value is None:
            return value
        tag, *parts = value
        if tag in (3, 4, 5, 6):
            return str(value)
        if tag in (17, 18):
            return str((tag, parts[0], self.resolve(parts[1])))
        if tag == 15:
            return str((tag, parts[0], self.resolve(parts[1])))
        return ' '.join(str(self.resolve(part)) for part in parts)


def instructions(code):
    lengths = [1] * 256
    for op in [0x10, 0x12, *range(0x15, 0x1a), *range(0x36, 0x3b), 0xa9, 0xbc]:
        lengths[op] = 2
    for op in [0x11, 0x13, 0x14, 0x84, *range(0x99, 0xa9), *range(0xb2, 0xb9), 0xbb, 0xbd, 0xc0, 0xc1, 0xc6, 0xc7]:
        lengths[op] = 3
    for op in [0xb9, 0xba, 0xc8, 0xc9]:
        lengths[op] = 5
    lengths[0xc5] = 4
    offset = 0
    while offset < len(code):
        opcode = code[offset]
        length = lengths[opcode]
        if opcode in (0xaa, 0xab):
            aligned = (offset + 4) & ~3
            if opcode == 0xaa:
                low, high = struct.unpack_from('>ii', code, aligned + 4)
                length = aligned - offset + 12 + (high - low + 1) * 4
            else:
                count = struct.unpack_from('>i', code, aligned + 4)[0]
                length = aligned - offset + 8 + count * 8
        elif opcode == 0xc4:
            length = 6 if code[offset + 1] == 0x84 else 4
        yield offset, opcode, code[offset + 1:offset + length]
        offset += length
    if offset != len(code):
        raise ValueError('Instruction stream does not end on a bytecode boundary')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('jar')
    parser.add_argument('class_name')
    parser.add_argument('--method')
    parser.add_argument('--match')
    args = parser.parse_args()
    class_name = args.class_name.removesuffix('.class').replace('.', '/') + '.class'
    with zipfile.ZipFile(args.jar) as archive:
        parsed = ClassFile(archive.read(class_name))
    print('CLASS', parsed.resolve(parsed.this_class))
    for access, name, descriptor, _ in parsed.fields:
        print('FIELD', hex(access), name, descriptor)
    cp_ops = {0x12, 0x13, 0x14, *range(0xb2, 0xbb), 0xbb, 0xbd, 0xc0, 0xc1, 0xc5}
    for access, name, descriptor, attrs in parsed.methods:
        if args.method and name != args.method:
            continue
        print('METHOD', hex(access), name, descriptor)
        if 'Code' not in attrs:
            continue
        raw = attrs['Code']
        length = struct.unpack_from('>I', raw, 4)[0]
        code = raw[8:8 + length]
        print(' CODE_LENGTH', length)
        for offset, opcode, operands in instructions(code):
            if opcode not in cp_ops:
                continue
            index = operands[0] if opcode == 0x12 else struct.unpack('>H', operands[:2])[0]
            reference = parsed.resolve(index)
            if args.match and not re.search(args.match, reference):
                continue
            print(' ', offset, hex(opcode), '#' + str(index), reference)


if __name__ == '__main__':
    main()
