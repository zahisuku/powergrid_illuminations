package com.github.zahisuku.powergrid_illuminations.block;

import com.github.zahisuku.powergrid_illuminations.electricity.sim.special.SwitchedPNJunctionWire;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;

import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import com.github.zahisuku.powergrid_illuminations.utility.Lang;
import org.patryk3211.powergrid.utility.Unit;

import java.util.List;

import net.minecraft.network.FriendlyByteBuf;
import org.patryk3211.powergrid.electricity.base.ElectricBehaviour;

import static net.minecraft.world.level.block.Block.UPDATE_ALL_IMMEDIATE;
import static com.github.zahisuku.powergrid_illuminations.PowerGridIlluminations.LOGGER;

public class LEDFixtureBlockEntity extends AbstractLedFixtureBlockEntity implements IHaveGoggleInformation {
    private SwitchedPNJunctionWire filament;

    public LEDFixtureBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, true);
    }

    @Override
    public void buildCircuit(CircuitBuilder builder) {
        builder.setTerminalCount(2);
        var anode = builder.terminalNode(0);
        var cathode = builder.terminalNode(1);
        // 5mm白色LEDの仕様
        // model: WP7113QWC/D
        // 動作点は3.3Vで20mA
        // 逆方向飽和電流, 直列抵抗, 温度（摂氏）, 理想係数, 絶縁破壊電圧, 降伏・飽和電流
        filament = new SwitchedPNJunctionWire(1e-26, 24,25, 1.95,
            3.1, 1e-12,
            anode,cathode,false
        );
        builder.add(filament);
    }

    @Override
    public void electricalTick() {
        super.electricalTick();
         if (level == null || level.isClientSide || filament == null || bulbState == null) {
            return;
        }
        // debug用
        // LOGGER.info("[LED Debug] id={}, State={}, V={}, G={}, Ieq={}, I={}",
        //     System.identityHashCode(filament),
        //     filament.getState(),
        //     filament.potentialDifference(),
        //     filament.conductance(),
        //     filament.current() -
        //         filament.conductance() * filament.potentialDifference(),
        //     filament.current()
        // );
        // 回路シミュレーションの値を同期用フィールドに保存する。
        syncedVoltage = filament.potentialDifference();
        syncedCurrent = filament.current();
        syncedTemperature = bulbState.getTemp();
    }

    public SwitchedPNJunctionWire getFilament() {
        return filament;
    }

    @Override
    public void setPowerLevel(int bulbPower) {
        level.setBlock(worldPosition, getBlockState().setValue(LEDFixtureBlock.POWER, bulbPower), UPDATE_ALL_IMMEDIATE);
    }

    @Override
    public int getPowerLevel() {
        return getBlockState().getValue(LEDFixtureBlock.POWER);
    }

    @Override
    public ItemRequirement getRequiredItems(BlockState state) {
        if(bulbState != null)
            return new ItemRequirement(ItemRequirement.ItemUseType.CONSUME, bulbState.getItem());
        return ItemRequirement.NONE;
    }

    public ItemInteractionResult setColor(DyeColor color) {
        if(bulbState == null)
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if(bulbState.setColor(color)) {
            notifyUpdate();
            return ItemInteractionResult.SUCCESS;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

       @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        Lang.translate("gui.led_fixture.info_header").forGoggles(tooltip);
        // 電圧
        Lang.builder().translate("gui.led_fixture.voltage")
                .style(ChatFormatting.GRAY)
                .forGoggles(tooltip);

        var voltageText = String.format(java.util.Locale.ROOT,"%.2f", syncedVoltage);
        Lang.builder()
                .text(voltageText)
                .add(Component.nullToEmpty(" "))
                .add(Unit.VOLTAGE.get())
                .style(ChatFormatting.BLUE)
                .forGoggles(tooltip, 1);

        // 電流
        Lang.builder().translate("gui.led_fixture.current")
                .style(ChatFormatting.GRAY)
                .forGoggles(tooltip);

        Lang.builder()
                .add(Unit.CURRENT.formatWithPrefixes(syncedCurrent))
                .style(ChatFormatting.GREEN)
                .forGoggles(tooltip, 1);

        // 温度
        Lang.builder()
                .text("Temp:")
                .style(ChatFormatting.GRAY)
                .forGoggles(tooltip);
        
        Lang.builder()
                .add(Unit.TEMPERATURE.formatWithPrefixes(syncedTemperature))
                .style(ChatFormatting.GREEN)
                .forGoggles(tooltip, 1);

        return true;
    }

    // ゴーグル表示用の同期済み電圧・電流。
    // サーバー側では送信元、クライアント側では受信先として使う。
    private double syncedVoltage;
    private double syncedCurrent;
    private double syncedTemperature;

    private final ElectricBehaviour.SyncAppender telemetrySyncAppender =
    new ElectricBehaviour.SyncAppender() {

        @Override
        public void writeToSync(FriendlyByteBuf buffer) {
            buffer.writeDouble(syncedVoltage);
            buffer.writeDouble(syncedCurrent);
            buffer.writeDouble(syncedTemperature);
        }

        @Override
        public void readFromSync(FriendlyByteBuf buffer) {
            syncedVoltage = buffer.readDouble();
            syncedCurrent = buffer.readDouble();
            syncedTemperature = buffer.readDouble();
        }
    };
    
    @Override
    protected ElectricBehaviour.SyncAppender getAdditionalSyncAppender() {
        return telemetrySyncAppender;
    }
}
