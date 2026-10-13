package by.sapphirus.entropy_ice_dragon.compat;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.attachment.AttachmentType;

/** Isolates attachment synchronization, which was added after early NeoForge 21.1 builds. */
public final class NeoForgeAttachmentCompat {
  private static final Method BUILDER_SYNC = findBuilderSync();

  private NeoForgeAttachmentCompat() {}

  /** Adds native synchronization when the running NeoForge version supports it. */
  public static <T> AttachmentType.Builder<T> withSync(
      AttachmentType.Builder<T> builder, StreamCodec<?, T> streamCodec) {
    if (BUILDER_SYNC == null) {
      return builder;
    }

    try {
      BUILDER_SYNC.invoke(builder, streamCodec);
      return builder;
    } catch (IllegalAccessException exception) {
      throw new IllegalStateException(
          "Cannot access NeoForge attachment synchronization", exception);
    } catch (InvocationTargetException exception) {
      Throwable cause = exception.getCause();
      if (cause instanceof RuntimeException runtimeException) {
        throw runtimeException;
      }
      if (cause instanceof Error error) {
        throw error;
      }
      throw new IllegalStateException("NeoForge attachment synchronization failed", cause);
    }
  }

  public static boolean hasNativeSync() {
    return BUILDER_SYNC != null;
  }

  private static Method findBuilderSync() {
    try {
      return AttachmentType.Builder.class.getMethod("sync", StreamCodec.class);
    } catch (NoSuchMethodException ignored) {
      return null;
    }
  }
}
