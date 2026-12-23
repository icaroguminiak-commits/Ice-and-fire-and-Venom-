package com.glitchcat.poisondragons.client.compat;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.client.gear.GearLook;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.core.data.AnimationFormat;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * SÓ CLIENTE. O golpe de corpo inteiro de cada elemento, com o Player Animator (opcional; o Serious Player Animations traz ele
 * junto). A nossa camada tem prioridade 1000 e a do Serious Player Animations, 1 e 2: o golpe genérico dele dá lugar ao do
 * elemento e volta quando este acaba; andar, nadar e montar continuam sendo os dele, porque aqui só se mexem as partes do golpe.
 * <p>
 * Ângulos em radianos: inclinação negativa ergue o braço para a frente.
 */
public final class SwordAnimations {
    private static final Map<Player, Integer> SWINGS = new WeakHashMap<>();

    private SwordAnimations() {
    }

    /** Quantos golpes este jogador já deu: alterna o lado. Não precisa do Player Animator. */
    public static int next(Player player) {
        return SWINGS.merge(player, 1, Integer::sum);
    }

    public static void init() {
        Lib.init();
    }

    public static void play(AbstractClientPlayer player, GearLook.Element element, boolean flip) {
        Lib.play(player, element, flip);
    }

    /** Se a camada do jogador está tocando um golpe nosso (vitrine). */
    public static boolean isPlaying(AbstractClientPlayer player) {
        return Lib.isPlaying(player);
    }

    /** Tudo que cita classes do Player Animator fica aqui dentro, para só carregar com ele instalado. */
    private static final class Lib {
        private static final ResourceLocation LAYER = PoisonDragons.id("sword");
        private static final KeyframeAnimation[] MOVES = new KeyframeAnimation[GearLook.Element.values().length * 4];

        static void init() {
            PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 1000, player -> new ModifierLayer<>());
        }

        @SuppressWarnings("unchecked")
        private static ModifierLayer<IAnimation> layer(AbstractClientPlayer player) {
            return PlayerAnimationAccess.getPlayerAssociatedData(player).get(LAYER) instanceof ModifierLayer<?> raw ? (ModifierLayer<IAnimation>) raw : null;
        }

        static boolean isPlaying(AbstractClientPlayer player) {
            ModifierLayer<IAnimation> layer = layer(player);
            return layer != null && layer.isActive();
        }

        static void play(AbstractClientPlayer player, GearLook.Element element, boolean flip) {
            ModifierLayer<IAnimation> layer = layer(player);
            if (layer == null) {
                return;
            }
            boolean left = (player.getMainArm() == HumanoidArm.LEFT) != (player.swingingArm == net.minecraft.world.InteractionHand.OFF_HAND);
            int i = element.ordinal() * 4 + (flip ? 1 : 0) + (left ? 2 : 0);
            if (MOVES[i] == null) {
                MOVES[i] = move(element, flip, left);
            }
            layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(2, Ease.INOUTSINE), new KeyframeAnimationPlayer(MOVES[i]));
        }

        private static KeyframeAnimation move(GearLook.Element element, boolean flip, boolean left) {
            Move m = new Move(left);
            float s = flip ? -1F : 1F;
            switch (element) {
                // machadada de cima, com o tronco descendo junto
                case FIRE -> m.length(9).arm('p', 0, -1.2F, 2, -3.0F, 5, -0.7F, 9, -0.5F).arm('y', 0, 0, 2, 0.35F * s, 5, -0.35F * s, 9, 0)
                        .off('p', 0, 0, 2, -1.6F, 5, 0.4F, 9, 0).body('p', 0, 0, 2, -0.15F, 5, 0.32F, 9, 0);
                // estocada seca e curta, segurada no fim
                case ICE -> m.length(8).arm('p', 0, -0.7F, 2, -0.8F, 3, -1.62F, 6, -1.6F, 8, -0.6F).arm('y', 0, 0, 2, 0.5F, 3, -0.05F * s, 8, 0)
                        .off('p', 0, 0, 3, 0.7F, 8, 0).body('y', 0, 0, 2, 0.35F, 3, -0.3F, 6, -0.3F, 8, 0);
                // dois cortes num golpe só
                case LIGHTNING -> m.length(7).arm('p', 0, -1.4F, 1, -2.3F, 3, -0.9F, 4, -2.0F, 6, -0.8F, 7, -0.4F)
                        .arm('y', 0, 0, 1, 0.8F * s, 3, -0.8F * s, 4, -0.7F * s, 6, 0.8F * s, 7, 0).body('y', 0, 0, 1, 0.25F * s, 3, -0.25F * s, 6, 0.2F * s, 7, 0);
                // corte baixo que sobe, com o corpo abaixado
                case POISON -> m.length(9).arm('p', 0, 0.3F, 2, 0.6F, 5, -2.1F, 9, -0.6F).arm('y', 0, 0, 2, 0.6F * s, 5, -0.5F * s, 9, 0)
                        .off('p', 0, 0, 3, -0.6F, 9, 0).body('p', 0, 0, 2, 0.3F, 5, -0.05F, 9, 0);
                // as duas mãos erguem e batem
                case SCULK -> m.length(10).arm('p', 0, -1.0F, 3, -2.9F, 6, -0.8F, 10, -0.5F).arm('y', 0, 0, 3, -0.3F, 10, 0)
                        .off('p', 0, -0.4F, 3, -2.7F, 6, -0.9F, 10, 0).off('y', 0, 0, 3, 0.4F, 6, 0.5F, 10, 0).body('p', 0, 0, 3, -0.2F, 6, 0.38F, 10, 0);
                // corte largo e redondo, o corpo vai atrás
                case WATER -> m.length(10).arm('p', 0, -1.2F, 3, -1.7F, 7, -1.35F, 10, -0.5F).arm('y', 0, 0, 3, 1.1F * s, 7, -1.1F * s, 10, 0)
                        .off('r', 0, 0, 4, -0.9F, 10, 0).body('y', 0, 0, 3, 0.5F * s, 7, -0.6F * s, 10, 0);
                // golpe torto, com um tranco
                case BACTERIA -> m.length(8).arm('p', 0, -1.0F, 2, -2.6F, 3, -2.2F, 4, -2.7F, 6, -0.4F, 8, -0.4F).arm('r', 0, 0, 2, 0.6F * s, 6, -0.6F * s, 8, 0)
                        .off('p', 0, 0, 2, -1.1F, 6, 0.5F, 8, 0).body('p', 0, 0, 2, 0.12F, 4, 0.02F, 6, 0.28F, 8, 0);
                // revés lento, quase flutuando
                case GHOST -> m.length(11).arm('p', 0, -0.8F, 4, -1.8F, 8, -1.5F, 11, -0.5F).arm('y', 0, 0, 4, -0.9F * s, 8, 0.9F * s, 11, 0)
                        .off('r', 0, 0, 4, -0.7F, 8, -0.8F, 11, 0).body('p', 0, 0, 4, -0.14F, 11, 0).body('y', 0, 0, 4, -0.3F * s, 8, 0.35F * s, 11, 0);
                // corte rápido de braço aberto, com meio giro do tronco
                case WIND -> m.length(7).arm('p', 0, -1.2F, 2, -1.6F, 5, -1.5F, 7, -0.5F).arm('y', 0, 0, 2, 1.3F * s, 5, -1.3F * s, 7, 0)
                        .off('r', 0, 0, 2, -1.3F, 5, -1.3F, 7, 0).body('y', 0, 0, 2, 0.8F * s, 5, -0.8F * s, 7, 0);
                // some de um lado e aparece do outro: quadros secos, sem meio-termo
                case END -> m.length(8).arm('p', 0, -1.2F, 2, -2.4F, 3, -1.0F, 6, -1.2F, 8, -0.5F).arm('y', 0, 0, 2, 0.9F * s, 3, -1.0F * s, 6, -0.9F * s, 8, 0)
                        .off('p', 0, 0, 2, -1.2F, 6, -1.0F, 8, 0).off('y', 0, 0, 2, 0.4F, 8, 0).body('y', 0, 0, 2, 0.3F * s, 3, -0.4F * s, 8, 0);
            }
            return m.b.build();
        }

        /** Monta a animação para o braço da espada; no canhoto, tudo espelhado. */
        private static final class Move {
            final KeyframeAnimation.AnimationBuilder b = new KeyframeAnimation.AnimationBuilder(AnimationFormat.JSON_EMOTECRAFT);
            final boolean left;

            Move(boolean left) {
                this.left = left;
            }

            Move length(int ticks) {
                this.b.beginTick = 0;
                this.b.endTick = ticks;
                this.b.stopTick = ticks + 3;
                this.b.isLooped = false;
                return this;
            }

            Move arm(char axis, float... keys) {
                return this.k(this.left ? this.b.leftArm : this.b.rightArm, axis, keys);
            }

            Move off(char axis, float... keys) {
                return this.k(this.left ? this.b.rightArm : this.b.leftArm, axis, keys);
            }

            /** O tronco (sem levar as pernas junto, para não girar quem está montado). */
            Move body(char axis, float... keys) {
                return this.k(this.b.torso, axis, keys);
            }

            private Move k(KeyframeAnimation.StateCollection part, char axis, float... keys) {
                KeyframeAnimation.StateCollection.State state = axis == 'p' ? part.pitch : axis == 'y' ? part.yaw : part.roll;
                part.setEnabled(true);
                state.setEnabled(true);
                for (int i = 0; i + 1 < keys.length; i += 2) {
                    state.addKeyFrame((int) keys[i], axis != 'p' && this.left ? -keys[i + 1] : keys[i + 1], Ease.INOUTSINE);
                }
                return this;
            }
        }
    }
}
