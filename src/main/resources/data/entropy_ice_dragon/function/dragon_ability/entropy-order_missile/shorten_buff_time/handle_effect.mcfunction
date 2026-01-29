# 将id同步到该层
data modify storage entropy_ice_dragon:ram entropy-order_missile.hidden_effect_tmp.id \
    set from storage entropy_ice_dragon:ram entropy-order_missile.buff_list[0].id

# 获取药水效果等级并将等级减一
execute store result score amplifier eid.math \
    run data get storage entropy_ice_dragon:ram entropy-order_missile.hidden_effect_tmp.amplifier

execute store result storage entropy_ice_dragon:ram entropy-order_missile.hidden_effect_tmp.amplifier int 1 \
    run scoreboard players remove amplifier eid.math 1

# 防止amplifier为空
execute unless data storage entropy_ice_dragon:ram entropy-order_missile.hidden_effect_tmp.amplifier \
    run data modify storage entropy_ice_dragon:ram entropy-order_missile.hidden_effect_tmp.amplifier set value 0



# 根据等级计算剩余时间
execute if score level eid.math matches 1 \
    store result storage entropy_ice_dragon:ram entropy-order_missile.hidden_effect_tmp.duration int 0.03 \
    run data get storage entropy_ice_dragon:ram entropy-order_missile.hidden_effect_tmp.duration
execute if score level eid.math matches 2 \
    store result storage entropy_ice_dragon:ram entropy-order_missile.hidden_effect_tmp.duration int 0.0225 \
    run data get storage entropy_ice_dragon:ram entropy-order_missile.hidden_effect_tmp.duration
execute if score level eid.math matches 3 \
    store result storage entropy_ice_dragon:ram entropy-order_missile.hidden_effect_tmp.duration int 0.015 \
    run data get storage entropy_ice_dragon:ram entropy-order_missile.hidden_effect_tmp.duration
execute if score level eid.math matches 4 \
    store result storage entropy_ice_dragon:ram entropy-order_missile.hidden_effect_tmp.duration int 0.0075 \
    run data get storage entropy_ice_dragon:ram entropy-order_missile.hidden_effect_tmp.duration

#tellraw @a [ \
#    "名称: ",{"storage":"entropy_ice_dragon:ram","nbt": "entropy-order_missile.hidden_effect_tmp.id"}, "\n",\
#    "等级: ",{"storage":"entropy_ice_dragon:ram","nbt": "entropy-order_missile.hidden_effect_tmp.amplifier"}, "\n",\
#    "时间: ",{"storage":"entropy_ice_dragon:ram","nbt": "entropy-order_missile.hidden_effect_tmp.duration"}, "\n"\
#]

function entropy_ice_dragon:dragon_ability/entropy-order_missile/shorten_buff_time/give_effect \
    with storage entropy_ice_dragon:ram entropy-order_missile.hidden_effect_tmp

# 终止条件
execute unless data storage entropy_ice_dragon:ram entropy-order_missile.hidden_effect_tmp.hidden_effect \
    run return fail

# 缓存下一级 hidden_effect
data modify storage entropy_ice_dragon:ram entropy-order_missile.hidden_effect_tmp \
    set from storage entropy_ice_dragon:ram entropy-order_missile.hidden_effect_tmp.hidden_effect

# 递归/循环
function entropy_ice_dragon:dragon_ability/entropy-order_missile/shorten_buff_time/handle_effect

