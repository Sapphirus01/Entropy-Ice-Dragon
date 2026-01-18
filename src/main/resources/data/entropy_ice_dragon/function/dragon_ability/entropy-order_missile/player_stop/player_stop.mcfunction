attribute @s generic.movement_speed base set -1

attribute @s generic.jump_strength base set -1

attribute @s player.block_interaction_range base set -10

attribute @s player.entity_interaction_range base set -10

attribute @s generic.flying_speed modifier add test -1 add_multiplied_total
attribute @s generic.flying_speed modifier remove test

# data merge entity @s {NoGravity:1b}