# 执行者: 需要被减少buff时间的实体
# 输入: 减少百分比

# 缓存生物的buff列表到命令存储
# executor/@s: projectile-hit living entity; position/rotation/dimension: hit entity
# attacker: expected to resolve to the projectile owner for the level query
# lifecycle: synchronous; shared storage/fake-player scratch is cleared before return
# requires: eid.math and an entity executor
data remove storage entropy_ice_dragon:ram entropy-order-missile
scoreboard players reset level eid.math
scoreboard players reset amplifier eid.math
data modify storage entropy_ice_dragon:ram entropy-order-missile.buff_list set from entity @s active_effects

# 移除药水效果
effect clear @s

# 获取玩家技能等级（等价于成长阶段）
execute on attacker store result score level eid.math run dragon-ability query @s dragonsurvival:entropy-order_missile level
# execute store result score level eid.math run dragon-ability query @s dragonsurvival:entropy-order_missile level


# 根据等级计算 left_percent = 1 - shorten_percent
# execute if score level eid.math matches 1 \
#     run scoreboard players set left_percent eid.math 60
# execute if score level eid.math matches 2 \
#     run scoreboard players set left_percent eid.math 45
# execute if score level eid.math matches 3 \
#     run scoreboard players set left_percent eid.math 30
# execute if score level eid.math matches 4 \
#     run scoreboard players set left_percent eid.math 15

# 遍历获取的药水列表
function entropy_ice_dragon:dragon_ability/entropy-order_missile/shorten_buff_time/for_buff_list

data remove storage entropy_ice_dragon:ram entropy-order-missile
scoreboard players reset level eid.math
scoreboard players reset amplifier eid.math
