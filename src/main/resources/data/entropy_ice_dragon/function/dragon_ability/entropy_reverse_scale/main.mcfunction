# 执行者: player


## 如果有效果则移除效果
# executor/@s: ability target player; position/rotation/dimension: target player
# lifecycle: synchronous; entropy_ice_dragon:ram scratch is cleared before return
# requires: eid.math and an entity executor
data remove storage entropy_ice_dragon:ram math
data remove storage entropy_ice_dragon:ram entropy_reverse_scale.buff_list
scoreboard players reset level eid.math
execute if predicate entropy_ice_dragon:entropy_reverse_scale/have_effect run return run function entropy_ice_dragon:dragon_ability/entropy_reverse_scale/when_clear

## 根据玩家技能等级给予药水效果
# 根据技能等级获取药水效果等级
execute store result score level eid.math run dragon-ability query @s dragonsurvival:entropy_reverse_scale level
execute store result storage entropy_ice_dragon:ram math.result int 1 run scoreboard players remove level eid.math 1

# 存储药水效果
data modify storage entropy_ice_dragon:ram entropy_reverse_scale.buff_list set from entity @s active_effects

# 给予药水效果
function entropy_ice_dragon:dragon_ability/entropy_reverse_scale/give_effect \
    with storage entropy_ice_dragon:ram math

data remove storage entropy_ice_dragon:ram math
data remove storage entropy_ice_dragon:ram entropy_reverse_scale.buff_list
scoreboard players reset level eid.math
