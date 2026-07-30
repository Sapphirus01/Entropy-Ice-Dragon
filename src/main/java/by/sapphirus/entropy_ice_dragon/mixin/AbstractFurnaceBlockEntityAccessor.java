package by.sapphirus.entropy_ice_dragon.mixin;

import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// 这个注解告诉Mixin框架，我们要往AbstractFurnaceBlockEntity类里“加料”了
@Mixin(AbstractFurnaceBlockEntity.class)
public interface AbstractFurnaceBlockEntityAccessor {

  // @Accessor注解会帮我们找到叫"dataAccess"的字段，并生成一个getter方法
  @Accessor("dataAccess")
  ContainerData getDataAccess();
}
