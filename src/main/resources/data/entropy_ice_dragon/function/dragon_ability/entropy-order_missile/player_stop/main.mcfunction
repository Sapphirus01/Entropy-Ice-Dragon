# 执行者: 被击中实体


scoreboard players set comparer eid.time 0

say 1

execute if score level eid.math matches 1 \
    run scoreboard players set @s eid.time 60
execute if score level eid.math matches 2 \
    run scoreboard players set @s eid.time 120
execute if score level eid.math matches 3 \
    run scoreboard players set @s eid.time 200
execute if score level eid.math matches 4 \
    run scoreboard players set @s eid.time 300

say 2

function entropy_ice_dragon:dragon_ability/entropy-order_missile/player_stop/player_stop

say 3
