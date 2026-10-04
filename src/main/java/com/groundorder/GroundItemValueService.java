package com.groundorder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemLayer;
import net.runelite.api.Model;
import net.runelite.api.Renderable;
import net.runelite.api.TileItem;
import net.runelite.client.game.ItemManager;

/**
 * Ranks a ground item pile's up-to-3 slots by value, then decides -- per draw call -- whether the
 * item currently being drawn should be shown at all (per-rank checkboxes, value/name filters, and
 * the focus item) and at what scale. Shared by the mesh DrawCallbacks hook so filtering, scaling
 * and the focus item all agree on the same ranking.
 */
class GroundItemValueService
{
	private static final long UNKNOWN_VALUE = -1L;

	// Fixed-point scale unity used by Model/Mesh.scale(x, y, z): 128 means "unscaled".
	private static final int SCALE_UNITY = 128;

	private final Client client;
	private final GroundOrderConfig config;
	private final ItemManager itemManager;

	// Cached parses of the comma-separated name-list config strings, memoized against the raw
	// string so repeated per-frame calls don't re-split it unless the user actually changed it.
	private String lastAlwaysHideRaw;
	private Set<String> alwaysHideNames = Collections.emptySet();
	private String lastShowAloneRaw;
	private Set<String> showAloneNames = Collections.emptySet();

	@Inject
	private GroundItemValueService(Client client, GroundOrderConfig config, ItemManager itemManager)
	{
		this.client = client;
		this.config = config;
		this.itemManager = itemManager;
	}

	/** One pile slot: the renderable occupying it, its value, and its value rank (1 = most valuable). */
	private static final class Slot
	{
		final Renderable renderable;
		final long value;
		int rank;

		Slot(Renderable renderable, long value)
		{
			this.renderable = renderable;
			this.value = value;
		}
	}

	/**
	 * Called once per pile slot draw call. Ranks the pile, applies this slot's rank-based show/hide
	 * and scale settings plus the value thresholds, and invokes {@code drawer} with the resulting
	 * model -- or not at all, if it should be hidden. The Model instance is the engine's
	 * shared/cached mesh for an item -- also used for its inventory icon, minimap dot, etc. -- so
	 * any scale is always undone before returning, regardless of how drawer behaves.
	 */
	void drawSlot(ItemLayer layer, Renderable r, Model model, BiConsumer<Renderable, Model> drawer)
	{
		List<Slot> slots = buildSlots(layer);

		Slot mySlot = null;
		for (Slot s : slots)
		{
			if (s.renderable == r)
			{
				mySlot = s;
				break;
			}
		}
		if (mySlot == null)
		{
			drawer.accept(r, model);
			return;
		}

		boolean focus = isFocus(mySlot);
		if (!isShown(mySlot, slots, focus))
		{
			return;
		}

		int percent = Math.max(10, Math.min(1000, focus ? config.focusItemScale() : scaleForRank(mySlot.rank)));
		if (percent == 100)
		{
			drawer.accept(r, model);
			return;
		}

		// scale(...) mutates the mesh's live, persistent vertex arrays in place. Undoing it with a
		// second inverse scale() call left a small fixed-point rounding error every round trip
		// (e.g. factor=136 inverts to 120, but 136*120=16320 != 128*128=16384), which compounded
		// on every draw call and visibly shrank the item over time. Snapshotting and restoring the
		// exact original floats avoids that rounding entirely.
		int factor = Math.round(SCALE_UNITY * percent / 100f);
		float[] xs = model.getVerticesX();
		float[] ys = model.getVerticesY();
		float[] zs = model.getVerticesZ();
		float[] origXs = xs.clone();
		float[] origYs = ys.clone();
		float[] origZs = zs.clone();

		model.scale(factor, factor, factor);
		try
		{
			drawer.accept(r, model);
		}
		finally
		{
			System.arraycopy(origXs, 0, xs, 0, xs.length);
			System.arraycopy(origYs, 0, ys, 0, ys.length);
			System.arraycopy(origZs, 0, zs, 0, zs.length);
		}
	}

	/**
	 * Builds the pile's present slots with their values, then ranks them by value descending (ties
	 * keep bottom-before-middle-before-top order) to assign rank 1 (most valuable) through rank N.
	 */
	private List<Slot> buildSlots(ItemLayer layer)
	{
		List<Slot> slots = new ArrayList<>(3);
		Renderable bottom = layer.getBottom();
		Renderable middle = layer.getMiddle();
		Renderable top = layer.getTop();
		if (bottom != null)
		{
			slots.add(new Slot(bottom, itemValue(bottom)));
		}
		if (middle != null)
		{
			slots.add(new Slot(middle, itemValue(middle)));
		}
		if (top != null)
		{
			slots.add(new Slot(top, itemValue(top)));
		}

		List<Slot> byValue = new ArrayList<>(slots);
		byValue.sort((a, b) -> Long.compare(b.value, a.value));
		for (int i = 0; i < byValue.size(); i++)
		{
			byValue.get(i).rank = i + 1;
		}
		return slots;
	}

	/**
	 * A slot is the pile's focus item if its name is in the "always defined as focus item" list, or
	 * if it's item #1 (most valuable) worth at least the configured focus value and isolation is
	 * enabled.
	 */
	private boolean isFocus(Slot slot)
	{
		if (matchesName(itemName(slot.renderable), showAloneNames()))
		{
			return true;
		}
		return config.renderFocusItemInIsolation() && slot.rank == 1 && slot.value >= config.focusItemValue();
	}

	private boolean anyFocus(List<Slot> slots)
	{
		for (Slot s : slots)
		{
			if (isFocus(s))
			{
				return true;
			}
		}
		return false;
	}

	private boolean isShown(Slot slot, List<Slot> slots, boolean focus)
	{
		if (matchesName(itemName(slot.renderable), alwaysHideNames()))
		{
			return false;
		}

		if (anyFocus(slots))
		{
			return focus;
		}

		switch (slot.rank)
		{
			case 1:
				if (!config.showItem1())
				{
					return false;
				}
				break;
			case 2:
				if (!config.showItem2())
				{
					return false;
				}
				break;
			case 3:
				if (!config.showItem3())
				{
					return false;
				}
				break;
			default:
				break;
		}

		if (config.hideBelowValue() && slot.value < config.minValueThreshold())
		{
			return false;
		}

		return true;
	}

	private int scaleForRank(int rank)
	{
		switch (rank)
		{
			case 1:
				return config.item1Scale();
			case 2:
				return config.item2Scale();
			case 3:
				return config.item3Scale();
			default:
				return 100;
		}
	}

	/**
	 * Resolves a pile slot's item name via the same canonicalized id used for pricing, or null if
	 * the slot is empty or isn't a TileItem.
	 */
	private String itemName(Renderable renderable)
	{
		if (!(renderable instanceof TileItem))
		{
			return null;
		}

		TileItem tileItem = (TileItem) renderable;
		int canonicalId = itemManager.canonicalize(tileItem.getId());
		ItemComposition comp = client.getItemDefinition(canonicalId);
		return comp == null ? null : comp.getName();
	}

	private boolean matchesName(String name, Set<String> names)
	{
		return name != null && !names.isEmpty() && names.contains(name.toLowerCase(Locale.ROOT));
	}

	private Set<String> alwaysHideNames()
	{
		String raw = config.alwaysHideItems();
		if (!Objects.equals(raw, lastAlwaysHideRaw))
		{
			lastAlwaysHideRaw = raw;
			alwaysHideNames = parseNames(raw);
		}
		return alwaysHideNames;
	}

	private Set<String> showAloneNames()
	{
		String raw = config.showAloneItems();
		if (!Objects.equals(raw, lastShowAloneRaw))
		{
			lastShowAloneRaw = raw;
			showAloneNames = parseNames(raw);
		}
		return showAloneNames;
	}

	private static Set<String> parseNames(String raw)
	{
		if (raw == null || raw.isBlank())
		{
			return Collections.emptySet();
		}

		Set<String> names = new HashSet<>();
		for (String token : raw.split(","))
		{
			String trimmed = token.trim();
			if (!trimmed.isEmpty())
			{
				names.add(trimmed.toLowerCase(Locale.ROOT));
			}
		}
		return names;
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

		long unitPrice;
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
