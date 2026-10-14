package by.sapphirus.entropy_ice_dragon.block;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class EIDBlocks {
  public static final DeferredRegister.Blocks BLOCKS =
      DeferredRegister.createBlocks(Entropy_ice_dragon.MODID);

  public static final DeferredBlock<EntropyFrostBerryBushBlock> ENTROPY_FROST_BERRY_BUSH =
      BLOCKS.registerBlock(
          "entropy_frost_berry_bush",
          EntropyFrostBerryBushBlock::new,
          BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT));

  private EIDBlocks() {}

  public static void register(IEventBus eventBus) {
    BLOCKS.register(eventBus);
  }
}
