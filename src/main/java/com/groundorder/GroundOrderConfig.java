package com.groundorder;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;

@ConfigGroup("groundorder")
public interface GroundOrderConfig extends Config
{
	enum PriceSource
	{
		GRAND_EXCHANGE,
		HIGH_ALCHEMY
	}

	@ConfigSection(
		name = "Sorting",
		description = "Ranks the pile's items by value into item #1 (most valuable), #2, and #3. Filtering, "
			+ "scaling, and the focus item below all act on these ranks.",
		position = 0
	)
	String sortingSection = "sortingSection";

	@ConfigItem(
		keyName = "priceSource",
		name = "Value type",
		description = "Whether ranking judges an item's value by its Grand Exchange price or its High Alchemy value",
		section = sortingSection,
		position = 0
	)
	default PriceSource priceSource()
	{
		return PriceSource.GRAND_EXCHANGE;
	}

	@ConfigSection(
		name = "Filtering and scaling",
		description = "Show/hide and resize each ranked item individually. Item 1 is always the most valuable item "
			+ "in the pile, item 2 the second most valuable, item 3 the least valuable, using the value type set "
			+ "above.",
		position = 1
	)
	String filterSection = "filterSection";

	@ConfigItem(
		keyName = "showItem1",
		name = "Show item 1",
		description = "Shows item #1, the most valuable item in the pile",
		section = filterSection,
		position = 0
	)
	default boolean showItem1()
	{
		return true;
	}

	@Range(min = 10, max = 1000)
	@ConfigItem(
		keyName = "item1Scale",
		name = "Item 1 size (%)",
		description = "Renders item #1 at this percentage of its normal mesh size. Min 10%, max 1000%.",
		section = filterSection,
		position = 1
	)
	default int item1Scale()
	{
		return 100;
	}

	@ConfigItem(
		keyName = "showItem2",
		name = "Show item 2",
		description = "Shows item #2, the second most valuable item in the pile",
		section = filterSection,
		position = 2
	)
	default boolean showItem2()
	{
		return true;
	}

	@Range(min = 10, max = 1000)
	@ConfigItem(
		keyName = "item2Scale",
		name = "Item 2 size (%)",
		description = "Renders item #2 at this percentage of its normal mesh size. Min 10%, max 1000%.",
		section = filterSection,
		position = 3
	)
	default int item2Scale()
	{
		return 100;
	}

	@ConfigItem(
		keyName = "showItem3",
		name = "Show item 3",
		description = "Shows item #3, the least valuable item in the pile",
		section = filterSection,
		position = 4
	)
	default boolean showItem3()
	{
		return true;
	}

	@Range(min = 10, max = 1000)
	@ConfigItem(
		keyName = "item3Scale",
		name = "Item 3 size (%)",
		description = "Renders item #3 at this percentage of its normal mesh size. Min 10%, max 1000%.",
		section = filterSection,
		position = 5
	)
	default int item3Scale()
	{
		return 100;
	}

	@ConfigItem(
		keyName = "alwaysHideItems",
		name = "Items to always hide completely",
		description = "Comma-separated item names to always hide, regardless of rank or value (e.g. Bones, Ashes, Feather)",
		section = filterSection,
		position = 6
	)
	default String alwaysHideItems()
	{
		return "";
	}

	@ConfigItem(
		keyName = "hideBelowValue",
		name = "Hide items below value",
		description = "Hides any item worth less than the threshold below, regardless of rank",
		section = filterSection,
		position = 7
	)
	default boolean hideBelowValue()
	{
		return false;
	}

	@ConfigItem(
		keyName = "minValueThreshold",
		name = "Minimum value (gp)",
		description = "Items worth less than this are hidden",
		section = filterSection,
		position = 8
	)
	default int minValueThreshold()
	{
		return 1000;
	}

	@ConfigSection(
		name = "Focus item",
		description = "Defines a value-based or name-based 'focus item' in the pile, and can render it alone with "
			+ "everything else in that pile hidden.",
		position = 2
	)
	String focusSection = "focusSection";

	@ConfigItem(
		keyName = "focusItemValue",
		name = "Focus item threshold",
		description = "An item worth at least this much (using the value type above) qualifies as the pile's focus item",
		section = focusSection,
		position = 0
	)
	default int focusItemValue()
	{
		return 100_000;
	}

	@ConfigItem(
		keyName = "renderFocusItemInIsolation",
		name = "Isolate focus item",
		description = "When item #1 (the most valuable item) qualifies as a focus item, hides every other item in that pile",
		section = focusSection,
		position = 1
	)
	default boolean renderFocusItemInIsolation()
	{
		return false;
	}

	@ConfigItem(
		keyName = "showAloneItems",
		name = "Focus items",
		description = "Comma-separated item names that are always treated as the pile's focus item and rendered "
			+ "alone, with everything else hidden (e.g. Clue scroll (elite))",
		section = focusSection,
		position = 2
	)
	default String showAloneItems()
	{
		return "";
	}

	@Range(min = 10, max = 1000)
	@ConfigItem(
		keyName = "focusItemScale",
		name = "Focus item scaling (%)",
		description = "Renders the focus item at this percentage of its normal mesh size when isolated. Min 10%, max 1000%.",
		section = focusSection,
		position = 3
	)
	default int focusItemScale()
	{
		return 150;
	}
}
