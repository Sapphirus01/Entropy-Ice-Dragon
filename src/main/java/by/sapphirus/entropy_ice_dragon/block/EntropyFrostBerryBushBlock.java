package by.sapphirus.entropy_ice_dragon.block;

import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/** A thornless farmland crop. Separate seeds keep placing and eating berries unambiguous. */
public final class EntropyFrostBerryBushBlock extends CropBlock {
  public static final MapCodec<EntropyFrostBerryBushBlock> CODEC =
      simpleCodec(EntropyFrostBerryBushBlock::new);

  public EntropyFrostBerryBushBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }

  @Override
  public MapCodec<? extends CropBlock> codec() {
    return CODEC;
  }

  @Override
  protected ItemLike getBaseSeedId() {
    return EIDItems.ENTROPY_FROST_BERRY_SEEDS.get();
  }

  @Override
  protected InteractionResult useWithoutItem(
      BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    if (!isMaxAge(state)) {
      return InteractionResult.PASS;
    }
    if (!level.isClientSide) {
      popResource(
          level,
          pos,
          new ItemStack(EIDItems.ENTROPY_FROST_BERRY.get(), 2 + level.random.nextInt(2)));
      BlockState harvested = getStateForAge(1);
      level.setBlock(pos, harvested, 2);
      level.playSound(
          null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 1.15F);
      level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, harvested));
    }
    return InteractionResult.sidedSuccess(level.isClientSide);
  }
}
