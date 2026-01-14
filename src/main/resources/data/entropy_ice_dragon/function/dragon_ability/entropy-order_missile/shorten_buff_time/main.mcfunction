# 执行者: 需要被减少buff时间的实体
# 输入: 减少百分比

# 缓存生物的buff列表到命令存储
data modify storage entropy_ice_dragon:ram entropy-order_missile.buff_list set from entity @s active_effects

# 遍历药水效果
scoreboard players set #level eid.math ?
scoreboard players set #t2 eid.math 3
# p level
scoreboard players operation #t2 eid.math *= #level eid.math
# base
scoreboard players add #t2 eid.math 1

