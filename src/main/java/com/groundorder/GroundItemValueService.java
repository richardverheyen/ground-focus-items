package com.groundorder;

import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemLayer;
import net.runelite.api.Renderable;
import net.runelite.api.TileItem;
import net.runelite.client.game.ItemManager;

/**
 * Resolves ground item values (GE or HA) and decides which pile slots the value-based rules
 * should hide. Shared by the mesh-hiding DrawCallbacks hook and the occluded-item overlay so
 * both agree on what's actually visible.
 */
class GroundItemValueService
{
	private static final long UNKNOWN_VALUE = -1L;

	private final Client client;
	private final GroundOrderConfig config;
	private final ItemManager itemManager;

	@Inject
	private GroundItemValueService(Client client, GroundOrderConfig config, ItemManager itemManager)
	{
		this.client = client;
		this.config = config;
		this.itemManager = itemManager;
	}

	/**
	 * Whether the value-based rules (low value / declutter) hide this pile slot. Re-derives the
	 * whole pile's values on every call since all three slots are cheaply available on ItemLayer.
	 */
	boolean shouldHide(ItemLayer layer, Renderable r)
	{
		long bottomValue = itemValue(layer.getBottom());
		long middleValue = itemValue(layer.getMiddle());
		long topValue = itemValue(layer.getTop());

		Renderable dominant = layer.getBottom();
		long dominantValue = bottomValue;
		if (middleValue > dominantValue)
		{
			dominant = layer.getMiddle();
			dominantValue = middleValue;
		}
		if (topValue > dominantValue)
		{
			dominant = layer.getTop();
			dominantValue = topValue;
		}

		if (config.declutterPile() && dominantValue >= config.declutterThreshold() && r != dominant)
		{
			return true;
		}

		long thisValue = itemValue(r);
		return config.hideLowValue() && thisValue != UNKNOWN_VALUE && thisValue < config.lowValueThreshold();
	}

	/**
	 * Resolves a pile slot's total value (unit price * quantity) using the configured price
	 * source, or UNKNOWN_VALUE if the slot is empty or isn't a TileItem.
	 */
	private long itemValue(Renderable renderable)
	{
		if (!(renderable instanceof TileItem))
		{
			return UNKNOWN_VALUE;
		}

		TileItem tileItem = (TileItem) renderable;
		int canonicalId = itemManager.canonicalize(tileItem.getId());

		int unitPrice;
		if (config.priceSource() == GroundOrderConfig.PriceSource.HIGH_ALCHEMY)
		{
			ItemComposition comp = client.getItemDefinition(canonicalId);
			unitPrice = comp == null ? 0 : comp.getHaPrice();
		}
		else
		{
			unitPrice = itemManager.getItemPrice(canonicalId);
		}

		return (long) unitPrice * Math.max(tileItem.getQuantity(), 1);
	}
}
