package io.github.arteltroyard.novaaudio.platform.minecraft

import net.minecraft.ChatFormatting
import net.minecraft.commands.CommandSourceStack
import net.minecraft.core.BlockPos
//? if >=1.19.3 {
import net.minecraft.core.registries.BuiltInRegistries
//?} else
/*import net.minecraft.core.Registry as BuiltInRegistries*/
import net.minecraft.core.particles.DustParticleOptions
import net.minecraft.network.chat.ClickEvent
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.HoverEvent
import net.minecraft.network.chat.MutableComponent
//? if >=1.21.11 {
import net.minecraft.resources.Identifier
import net.minecraft.server.players.NameAndId
//?} else
/*import net.minecraft.resources.ResourceLocation as Identifier*/
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
//? if <1.21.11 {
//? if >=1.19.3 {
import org.joml.Vector3f
//?} else
/*import com.mojang.math.Vector3f*/
//?}

// Everything that Minecraft versions spell differently. The rest of this package reads the same for all of them.

/** An id with Nova Audio's own namespace. */
fun audioId(path: String): Identifier =
    //? if >=1.21 {
    Identifier.fromNamespaceAndPath("novaaudio", path)
    //?} else
    /*Identifier("novaaudio", path)*/

internal fun ServerLevel.id(): String =
    //? if >=1.21.11 {
    dimension().identifier().toString()
    //?} else
    /*dimension().location().toString()*/

internal fun ServerLevel.blockId(pos: BlockPos): String = BuiltInRegistries.BLOCK.getKey(getBlockState(pos).block).toString()

/** The world the player is in. */
internal fun ServerPlayer.world(): ServerLevel =
    //? if >=1.21.11 {
    level()
    //?} else
    /*
    //? if >=1.20 {
    serverLevel()
    //?}
    //? if <1.20 {
    getLevel()
    //?}
    */

internal fun ServerPlayer.heldItem(): String = BuiltInRegistries.ITEM.getKey(mainHandItem.item).toString()

internal fun ServerPlayer.isOperator(): Boolean =
    //? if >=1.21.11 {
    world().server.playerList.isOp(NameAndId(gameProfile))
    //?} else
    /*world().server.playerList.isOp(gameProfile)*/

internal fun text(text: String): MutableComponent =
    //? if >=1.19 {
    Component.literal(text)
    //?} else
    /*net.minecraft.network.chat.TextComponent(text)*/

/** A word in chat that runs [command] when clicked and shows [hint] while pointing at it. */
internal fun button(label: String, command: String, hint: String): Component = text("[$label]").withStyle { style ->
    style.withColor(ChatFormatting.AQUA)
        //? if >=1.21.5 {
        .withClickEvent(ClickEvent.RunCommand(command))
        .withHoverEvent(HoverEvent.ShowText(text(hint)))
        //?} else
        /*.withClickEvent(ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
        .withHoverEvent(HoverEvent(HoverEvent.Action.SHOW_TEXT, text(hint)))*/
}

internal fun ServerPlayer.tell(message: Component) {
    //? if >=1.19 {
    sendSystemMessage(message)
    //?} else
    /*sendMessage(message, net.minecraft.Util.NIL_UUID)*/
}

internal fun CommandSourceStack.tell(message: Component) {
    //? if >=1.19 {
    sendSystemMessage(message)
    //?} else
    /*sendSuccess(message, false)*/
}

/** Colored dust. [color] is 0xRRGGBB. */
internal fun dust(color: Int, size: Float): DustParticleOptions =
    //? if >=1.21.11 {
    DustParticleOptions(color, size)
    //?} else
    /*DustParticleOptions(Vector3f((color shr 16 and 0xFF) / 255f, (color shr 8 and 0xFF) / 255f, (color and 0xFF) / 255f), size)*/

internal fun ServerLevel.showParticle(player: ServerPlayer, dust: DustParticleOptions, x: Double, y: Double, z: Double) {
    //? if >=1.21.11 {
    sendParticles(player, dust, false, false, x, y, z, 1, 0.0, 0.0, 0.0, 0.0)
    //?} else
    /*sendParticles(player, dust, false, x, y, z, 1, 0.0, 0.0, 0.0, 0.0)*/
}
