package com.github.zahisuku.powergrid_illuminations.circuits.components;

import com.github.zahisuku.powergrid_illuminations.PowerGridIlluminations;
import com.google.common.collect.ImmutableCollection;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.render.RenderTypes;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

import org.jetbrains.annotations.NotNull;
import org.patryk3211.powergrid.circuits.circuitboard.CircuitBoardBlockEntity;
import org.patryk3211.powergrid.circuits.circuitboard.ComponentCircuitBuilder;
import org.patryk3211.powergrid.circuits.components.*;
import org.patryk3211.powergrid.circuits.components.properties.ComponentProperty;
import org.patryk3211.powergrid.circuits.components.properties.ConstantProperty;
import org.patryk3211.powergrid.circuits.components.properties.EnumProperty;
import org.patryk3211.powergrid.circuits.schematic.ComponentFootprint;
import org.patryk3211.powergrid.circuits.schematic.PlacedComponent;
import org.patryk3211.powergrid.circuits.thermal.ThermalBuilder;
import org.patryk3211.powergrid.electricity.sim.AbstractElectricWire;
import org.patryk3211.powergrid.electricity.sim.special.PNJunctionWire;
import org.patryk3211.powergrid.utility.Unit;

import static com.github.zahisuku.powergrid_illuminations.PowerGridIlluminations.MOD_ID;


public class LedComponent extends OrientableComponent
        implements IRenderedComponent, IGoggleLabel {
        public static final PartialModel LED_BULB = PartialModel.of(PowerGridIlluminations.asResource("component/led_bulb_bulb"));
        public static final PartialModel LED_GLOW = PartialModel.of(PowerGridIlluminations.asResource("component/led_bulb_glow"));
        // クラスの基本構造
        public static final EnumProperty<DyeColor> COLOR =
                new EnumProperty<>(
                        MOD_ID,
                        "color",
                        DyeColor.class
                );

        public LedComponent(ComponentFootprint footprint) {
                super(footprint);
        }

        @Override
        protected void addProperties(
                ImmutableCollection.Builder<ComponentProperty<?>> properties
        ) {
                super.addProperties(properties);

                // 定格値 視覚化用なので、随時変更
                properties.add(
                        LABEL,
                        COLOR,
                        voltage(3.3f),
                        power(0.1f)
                );
        }

        
        // bake
        @Override
        public void bake(
                @NotNull PlacedComponent placed,
                @NotNull ComponentCircuitBuilder builder,
                ThermalBuilder.@NotNull IEmitter thermals
        ) {
                // LEDの電気モデルを作成 随時変更
                var led = new PNJunctionWire(
                        5.47e-9,
                        0.075f,
                        22,
                        1.783,
                        1000,
                        1e-6,
                        builder.terminalNode(1),
                        builder.terminalNode(0)
                );

                builder.add(led);
                placed.add(led);

                // 描画用データ
                var data = new FloatPair();
                placed.customData = data;

                // 熱モデル 仮
                thermals.builder()
                        .setMaxPower(0.1f, 120f)
                        .setOverheatTemperature(120f)
                        .setThermalMass(0.01f)
                        .withTemperatureCallback(led::setTemperatureCelsius)
                        .addHeatSource(led);
        }

        // tick
        @Override
        public boolean tick(@NotNull PlacedComponent placed) {
        if (!placed.isClient())
                return false;
        var wires = placed.wires;
        if (wires instanceof AbstractElectricWire led) {

                // 順方向電流[A]を取得する
                double current = led.current();

                // 20mAを最大輝度の基準とする
                double brightness = Mth.clamp(
                        current / 0.02f,
                        0.0f,
                        1.0f
                );
        }

        renderDataTick(placed);
        return true;
        }

        
        // render
        @Override
        public void render(
                CircuitBoardBlockEntity be,
                PlacedComponent placed,
                float partialTicks,
                PoseStack ms,
                MultiBufferSource bufferSource,
                int light,
                int overlay
        ) {
        var color = placed.get(COLOR).getTextureDiffuseColor();

        var red = (color >> 16) & 0xFF;
        var green = (color >> 8) & 0xFF;
        var blue = color & 0xFF;

        // LED本体
        var bulb = CachedBuffers.partial(
                LED_BULB,
                be.getBlockState()
        );

        bulb.color(red, green, blue, 255)
                .light(light)
                .renderInto(
                        ms,
                        bufferSource.getBuffer(RenderType.cutoutMipped())
                );

        
        // 発光量
        float brightness = 0.0f;

        if (placed.customData instanceof FloatPair data) {
                brightness = data.lerped(partialTicks);
        }

        if (brightness <= 0.0f)
                return;

        int r = (int) (red * brightness);
        int g = (int) (green * brightness);
        int b = (int) (blue * brightness);

        // LEDの発光部分
        var glow = CachedBuffers.partial(
                LED_GLOW,
                be.getBlockState()
        );

        glow.disableDiffuse()
                .color(r, g, b, 255)
                .light(LightTexture.FULL_BRIGHT)
                .renderInto(
                        ms,
                        bufferSource.getBuffer(RenderTypes.additive())
                );
        }

}