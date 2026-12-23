package com.glitchcat.poisondragons.client.compat;

import net.minecraft.client.renderer.RenderType;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.client.texture.DragonTexture;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraftforge.fml.ModList;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * Compatibilidade com pacotes de shaders (Oculus/Iris), sem depender deles para compilar ou rodar: tudo é achado por
 * reflexão, e se a versão instalada não tiver alguma parte, só aquela parte fica desligada.
 * <ul>
 *     <li>{@link #shadersOn()}: há um pacote ligado. O cromado muda a textura e o reflexo conforme isso.</li>
 *     <li>{@link #shadowPass()}: o jogo está desenhando só as sombras (olhos, brilho e reflexo não fazem sombra).</li>
 *     <li>Mapa de material: as {@link DragonTexture} entregam ao Iris um mapa LabPBR próprio (metal polido nos cromados,
 *     emissão nos olhos, no sculk e nos luminosos), como um pacote de texturas com {@code _s.png} faria.</li>
 * </ul>
 */
public final class ShaderCompat {
    private static final boolean PRESENT = ModList.get().isLoaded("oculus") || ModList.get().isLoaded("iris");
    private static final String[] API = {"net.irisshaders.iris.api.v0.IrisApi"};
    private static final String[] PBR_PACKAGES = {"net.irisshaders.iris.texture.pbr.loader.", "net.irisshaders.iris.pbr.loader.",
            "net.coderbot.iris.texture.pbr.loader."};

    private static MethodHandle inUse;
    private static MethodHandle shadow;
    private static boolean on;
    /** O que o Iris sabe da entidade que está sendo desenhada; os pacotes leem isso em cada vértice. */
    private static MethodHandle entity, blockEntity, item;
    /** De que jeito um tipo de desenho se mistura à cena: decide a vez dele no lote do Iris. */
    private static MethodHandle getBlending, setBlending;
    private static final String[] STATES = {"net.irisshaders.iris.uniforms.CapturedRenderingState", "net.coderbot.iris.uniforms.CapturedRenderingState"};
    private static final String[] BLENDINGS = {"net.irisshaders.batchedentityrendering.impl.", "net.coderbot.batchedentityrendering.impl."};

    private ShaderCompat() {
    }

    /** Chamar uma vez, na preparação do cliente. */
    public static void init() {
        if (!PRESENT) {
            return;
        }
        for (String name : API) {
            try {
                Class<?> api = Class.forName(name);
                Object instance = api.getMethod("getInstance").invoke(null);
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                MethodType query = MethodType.methodType(boolean.class);
                inUse = lookup.findVirtual(api, "isShaderPackInUse", query).bindTo(instance);
                shadow = lookup.findVirtual(api, "isRenderingShadowPass", query).bindTo(instance);
            } catch (ReflectiveOperationException | LinkageError e) {
                PoisonDragons.LOGGER.warn("API de shaders não encontrada ({}): {}", name, e.toString());
            }
        }
        MethodHandles.Lookup lookup = MethodHandles.publicLookup();
        for (String name : STATES) {
            try {
                Class<?> type = Class.forName(name);
                Object instance = type.getField("INSTANCE").get(null);
                MethodType number = MethodType.methodType(int.class);
                MethodHandle e = lookup.findVirtual(type, "getCurrentRenderedEntity", number).bindTo(instance);
                MethodHandle b = lookup.findVirtual(type, "getCurrentRenderedBlockEntity", number).bindTo(instance);
                item = lookup.findVirtual(type, "getCurrentRenderedItem", number).bindTo(instance);
                blockEntity = b;
                entity = e;
                break;
            } catch (ReflectiveOperationException | LinkageError e) {
                // outra versão: tenta o próximo nome
            }
        }
        for (String pkg : BLENDINGS) {
            try {
                Class<?> holder = Class.forName(pkg + "BlendingStateHolder"), kind = Class.forName(pkg + "TransparencyType");
                MethodHandle get = lookup.findVirtual(holder, "getTransparencyType", MethodType.methodType(kind));
                setBlending = lookup.findVirtual(holder, "setTransparencyType", MethodType.methodType(void.class, kind));
                getBlending = get;
                break;
            } catch (ReflectiveOperationException | LinkageError e) {
                // idem
            }
        }
        for (String pkg : PBR_PACKAGES) {
            try {
                registerMaterials(pkg);
                PoisonDragons.LOGGER.info("Mapas de material dos dragões registrados nos shaders");
                return;
            } catch (ClassNotFoundException e) {
                // outra versão: tenta o próximo pacote
            } catch (ReflectiveOperationException | LinkageError e) {
                PoisonDragons.LOGGER.warn("Mapas de material indisponíveis nesta versão dos shaders: {}", e.toString());
                return;
            }
        }
    }

    /** {@code PBRTextureLoaderRegistry.INSTANCE.register(DragonTexture.class, loader)}. */
    private static void registerMaterials(String pkg) throws ReflectiveOperationException {
        Class<?> registry = Class.forName(pkg + "PBRTextureLoaderRegistry");
        Class<?> loader = Class.forName(pkg + "PBRTextureLoader");
        Class<?> consumer = Class.forName(pkg + "PBRTextureLoader$PBRTextureConsumer");
        Method accept = consumer.getMethod("acceptSpecularTexture", AbstractTexture.class);
        Object proxy = Proxy.newProxyInstance(loader.getClassLoader(), new Class<?>[]{loader}, (self, method, args) -> {
            switch (method.getName()) {
                case "load" -> {
                    if (args[0] instanceof DragonTexture texture && texture.material() != null) {
                        NativeImage source = texture.material();
                        NativeImage copy = new NativeImage(source.format(), source.getWidth(), source.getHeight(), false);
                        copy.copyFrom(source);
                        accept.invoke(args[2], new DynamicTexture(copy)); // o Iris fecha esta cópia junto com a textura
                    }
                    return null;
                }
                case "hashCode" -> {
                    return System.identityHashCode(self);
                }
                case "equals" -> {
                    return self == args[0];
                }
                case "toString" -> {
                    return "poisondragons material loader";
                }
                default -> {
                    return null;
                }
            }
        });
        Object instance = registry.getField("INSTANCE").get(null);
        registry.getMethod("register", Class.class, loader).invoke(instance, DragonTexture.class, proxy);
    }

    /** Se há um pacote de shaders ligado (atualizado uma vez por tick em {@link #tick()}). */
    public static boolean shadersOn() {
        return on;
    }

    public static void tick() {
        on = query(inUse);
    }

    /** Se o que está sendo desenhado agora é o mapa de sombras. */
    public static boolean shadowPass() {
        return on && query(shadow);
    }

    /** Se dá para entregar vértices prontos a esta versão dos shaders com tudo o que ela põe neles. */
    public static boolean canSkin() {
        return entity != null && getBlending != null;
    }

    public static int entity() {
        return number(entity);
    }

    public static int blockEntity() {
        return number(blockEntity);
    }

    public static int item() {
        return number(item);
    }

    private static int number(MethodHandle handle) {
        try {
            return handle == null ? 0 : (int) handle.invokeExact();
        } catch (Throwable t) {
            return 0;
        }
    }

    /** Põe {@code copy} na mesma vez de {@code base} no lote do Iris. */
    public static void sameBlending(RenderType base, RenderType copy) {
        try {
            setBlending.invoke(copy, getBlending.invoke(base));
        } catch (Throwable t) {
            PoisonDragons.LOGGER.warn("Ordem de desenho dos shaders não encontrada: {}", t.toString());
        }
    }

    private static boolean query(MethodHandle handle) {
        if (handle == null) {
            return false;
        }
        try {
            return (boolean) handle.invokeExact();
        } catch (Throwable t) {
            return false;
        }
    }
}
