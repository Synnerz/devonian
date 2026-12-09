package com.github.synnerz.devonian.mixin;

import com.github.synnerz.devonian.features.misc.chat.CommandAliases;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.commands.suggestions.SuggestionContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CommandSuggestions.class)
public class CommandSuggestionsMixin {
    @WrapOperation(
            method = "updateCommandInfo",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/commands/SuggestionBox;parse(Lcom/mojang/brigadier/StringReader;Lnet/minecraft/commands/suggestions/SuggestionContext;)Lnet/minecraft/commands/SuggestionBox$Result;"
            )
    )
    private SuggestionBox.Result devonian$onUpdateCommandInfo(
            SuggestionBox instance,
            StringReader commandReader,
            SuggestionContext context,
            Operation<SuggestionBox.Result> original
    ) {
        var aliases = CommandAliases.INSTANCE.getAliases();
        if (!aliases.isEmpty()) {
            aliases.forEach((alias) -> {
                instance.dispatcher.register(LiteralArgumentBuilder.literal(alias));
            });
            return instance.parse(commandReader, context);
        }

        return original.call(instance, commandReader, context);
    }
}
