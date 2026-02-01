# 判断列表是否为空（递归终止条件）
execute unless data storage entropy_ice_dragon:ram entropy_reverse_scale.buff_list[0] \
    run return fail

# 遍历药水效果列表
data modify storage entropy_ice_dragon:ram entropy_reverse_scale.buff \
    set from storage entropy_ice_dragon:ram entropy_reverse_scale.buff_list[0]

# 给予效果
function entropy_ice_dragon:dragon_ability/entropy_reverse_scale/return_buff \
    with storage entropy_ice_dragon:ram entropy_reverse_scale.buff

# 删除第一项
data remove storage entropy_ice_dragon:ram entropy_reverse_scale.buff_list[0]

say 1

# 递归
function entropy_ice_dragon:dragon_ability/entropy_reverse_scale/for_buff_list