# 执行者: player


## 如果有效果则移除效果
execute if predicate entropy_ice_dragon:entropy_reverse_scale/have_effect run return run effect clear @s entropy_ice_dragon:entropy_ice_scale

## 根据玩家技能等级给予药水效果
# 根据技能等级获取药水效果等级
execute store result score level eid.math run dragon-ability query @s dragonsurvival:entropy_reverse_scale level
execute store result storage entropy_ice_dragon:ram math.result int 1 run scoreboard players remove level eid.math 1
# 给予药水效果
function entropy_ice_dragon:dragon_ability/entropy_reverse_scale/give_effect \
    with storage entropy_ice_dragon:ram math
