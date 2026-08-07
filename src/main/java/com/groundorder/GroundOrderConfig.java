package com.groundorder;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

@ConfigGroup("groundorder")
public interface GroundOrderConfig extends Config
{
	enum PriceSource
	{
		GRAND_EXCHANGE,
		HIGH_ALCHEMY
	}

	@ConfigItem(
		keyName = "priceSource",
		name = "Value type",
		description = "Whether the rules below judge an item's value by its Grand Exchange price or its High Alchemy value",
		position = 0
	)
	default PriceSource priceSource()
	{
		return PriceSource.GRAND_EXCHANGE;
	}

	@ConfigSection(
		name = "Hide low value items",
		description = "Hide items in a ground pile that aren't worth looking at",
		position = 1
	)
	String lowValueSection = "lowValueSection";

	@ConfigItem(
		keyName = "hideLowValue",
		name = "Hide low value items",
		description = "Hides any ground item worth less than the threshold below",
		section = lowValueSection,
		position = 0
	)
	default boolean hideLowValue()
	{
		return false;
	}

	@ConfigItem(
		keyName = "lowValueThreshold",
		name = "Threshold (gp)",
		description = "Ground items worth less than this are hidden",
		section = lowValueSection,
		position = 1
	)
	default int lowValueThreshold()
	{
		return 1000;
	}

	@ConfigSection(
		name = "Show only the most valuable item",
		description = "Declutter a pile down to just its best item once it's worth noticing",
		position = 2
	)
	String declutterSection = "declutterSection";

	@ConfigItem(
		keyName = "declutterPile",
		name = "Show only the most valuable item",
		description = "When a pile's most valuable item is worth at least the threshold below, hides every other item in that pile",
		section = declutterSection,
		position = 0
	)
	default boolean declutterPile()
	{
		return false;
	}

	@ConfigItem(
		keyName = "declutterThreshold",
		name = "Threshold (gp)",
		description = "A pile is decluttered down to one item once its most valuable item reaches this value",
		section = declutterSection,
		position = 1
	)
	default int declutterThreshold()
	{
		return 100_000;
	}
}
