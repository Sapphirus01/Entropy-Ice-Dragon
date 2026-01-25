# attribute @s generic.movement_speed modifier remove test1

# attribute @s generic.jump_strength modifier remove test2

# attribute @s player.block_interaction_range modifier remove test3

# attribute @s player.entity_interaction_range modifier remove test4

# attribute @s generic.flying_speed modifier remove test5

#attribute @s generic.movement_speed base set -1
# attribute @s generic.movement_speed modifier add test1 -1 add_multiplied_total
# attribute @s generic.movement_speed modifier remove test

#attribute @s generic.jump_strength base set -1
# attribute @s generic.jump_strength modifier add test2 -1 add_multiplied_total

#attribute @s player.block_interaction_range base set -10
# attribute @s player.block_interaction_range modifier add test3 -10 add_multiplied_total

#attribute @s player.entity_interaction_range base set -10
# attribute @s player.entity_interaction_range modifier add test4 -10 add_multiplied_total

# attribute @s generic.flying_speed base set -1
# attribute @s generic.flying_speed modifier add test5 -1 add_multiplied_total
# attribute @s generic.flying_speed modifier remove test

data merge entity @s {NoAI:0b}

say 6