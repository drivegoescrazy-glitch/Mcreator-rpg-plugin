if (${input$entity} instanceof net.minecraft.world.entity.player.Player _rpgModPlayer) {
	${package}.rpgstats.RpgStatsEngine.addPlayerModifier(_rpgModPlayer, ${input$stat}, ${input$amount}, ${input$multiplicative}, ${input$source});
}
