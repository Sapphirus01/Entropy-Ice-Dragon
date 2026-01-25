execute unless score time eid.time matches 0 \
    run scoreboard players remove time eid.time 1


execute if score time eid.time matches 0 \
    run function entropy_ice_dragon:dragon_ability/entropy-order_missile/player_stop/recover

execute if score time eid.time matches 0 \
    run scoreboard players reset time eid.time