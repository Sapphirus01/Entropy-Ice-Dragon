# 当列表为空则跳出循环
execute unless data storage entropy_ice_dragon:ram entropy-order_missile.buff_list[0] \
    run return fail

# 取第一个元素
data modify storage entropy_ice_dragon:ram entropy-order_missile.hidden_effect_tmp \
    set from storage entropy_ice_dragon:ram entropy-order_missile.buff_list[0]

# 递归药水
function entropy_ice_dragon:dragon_ability/entropy-order_missile/shorten_buff_time/handle_effect

# 移除第一个元素
data remove storage entropy_ice_dragon:ram entropy-order_missile.buff_list[0]

# 递归/循环
function entropy_ice_dragon:dragon_ability/entropy-order_missile/shorten_buff_time/for_buff_list