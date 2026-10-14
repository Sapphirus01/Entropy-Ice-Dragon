package by.sapphirus.entropy_ice_dragon.gametest;

import by.sapphirus.entropy_ice_dragon.service.EntropyExperienceMath;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Regression checks to run from IntelliJ IDEA; not executed by the editing workflow. */
@GameTestHolder("minecraft")
public class EntropyExperienceGameTests {
  @GameTest(template = "bastion/mobs/empty")
  @PrefixGameTestTemplate(false)
  public void entropyBoundaryDoesNotJumpDamage(GameTestHelper helper) {
    double below = EntropyExperienceMath.damageTakenMultiplier(14.999);
    double above = EntropyExperienceMath.damageTakenMultiplier(15.001);
    if (Math.abs(above - below) > 0.002
        || EntropyExperienceMath.damageTakenMultiplier(0.0) != 0.5
        || EntropyExperienceMath.damageTakenMultiplier(20.0) != 1.5) {
      helper.fail("Entropy damage must cross 15 continuously while retaining endpoint strengths");
      return;
    }
    float previous = 0.0F;
    for (int step = 0; step <= 240; step++) {
      float damage = step / 20.0F;
      float result = EntropyExperienceMath.tenacityDamage(damage, 1.0F);
      if (!Float.isFinite(result)
          || result < previous
          || result > damage
          || result - previous > 0.4F) {
        helper.fail("Tenacity must remain bounded and monotone without a discontinuity");
        return;
      }
      previous = result;
    }
    helper.succeed();
  }

  @GameTest(template = "bastion/mobs/empty")
  @PrefixGameTestTemplate(false)
  public void fireGraceFadesInsteadOfSwitchingOff(GameTestHelper helper) {
    double beginning = EntropyExperienceMath.fireDamageMultiplier(12.0, 8.0, 40);
    double middle = EntropyExperienceMath.fireDamageMultiplier(12.0, 8.0, 20);
    double end = EntropyExperienceMath.fireDamageMultiplier(12.0, 8.0, 0);
    if (beginning != 0.0
        || !(middle > beginning && middle < end)
        || end != 1.0
        || EntropyExperienceMath.fireDamageMultiplier(7.9, 8.0, 0) != 0.0) {
      helper.fail("A departing low-entropy shield must fade over its grace interval");
      return;
    }
    if (!Double.isFinite(EntropyExperienceMath.damageTakenMultiplier(Double.NaN))
        || !Double.isFinite(
            EntropyExperienceMath.manaRegenerationBonus(Double.POSITIVE_INFINITY))) {
      helper.fail("Invalid entropy must not create non-finite attribute or damage values");
      return;
    }
    helper.succeed();
  }
}
