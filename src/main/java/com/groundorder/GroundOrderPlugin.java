package com.groundorder;

import com.google.inject.Provides;
import java.util.Set;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.ItemLayer;
import net.runelite.api.Model;
import net.runelite.api.Projection;
import net.runelite.api.Renderable;
import net.runelite.api.Scene;
import net.runelite.api.SceneTileModel;
import net.runelite.api.SceneTilePaint;
import net.runelite.api.Texture;
import net.runelite.api.TileObject;
import net.runelite.api.WorldView;
import net.runelite.api.events.ClientTick;
import net.runelite.api.hooks.DrawCallbacks;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

/**
 * Wraps the client's DrawCallbacks to selectively suppress the draw calls the engine makes for
 * the bottom/middle/top renderables of a tile's ItemLayer (the "pile" of up to 3 ground items
 * shown on a tile), based on each item's Grand Exchange or High Alchemy value.
 */
@Slf4j
@PluginDescriptor(
	name = "Ground Focus Items",
	description = "Jagex sends your client 3 item meshes per stack.",
	tags = {"ground", "items", "value", "hide", "sort", "scale"}
)
public class GroundOrderPlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private GroundItemValueService valueService;

	private DrawCallbacks original;

	@Provides
	GroundOrderConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(GroundOrderConfig.class);
	}

	@Override
	protected void startUp()
	{
		clientThread.invoke(this::ensureDrawCallbacksInstalled);
	}

	/**
	 * The real renderer (GpuPlugin) may not have installed its DrawCallbacks yet when this
	 * plugin's startUp() runs, and it may also install/replace its callbacks again after us
	 * (e.g. if it's toggled or starts later). Rewrapping on every ClientTick makes this
	 * self-healing instead of racing plugin startup order. ClientTick (unlike GameTick) fires
	 * every client frame regardless of login state, so this also recovers while still sitting at
	 * the login screen instead of only once logged into a world. Runs on the client thread
	 * already since it's a @Subscribe handler invoked from Callbacks.post().
	 */
	@Subscribe
	public void onClientTick(ClientTick event)
	{
		ensureDrawCallbacksInstalled();
	}

	private void ensureDrawCallbacksInstalled()
	{
		DrawCallbacks current = client.getDrawCallbacks();
		if (current == null || current instanceof ItemLayerInspectingDrawCallbacks)
		{
			return;
		}

		original = current;
		client.setDrawCallbacks(new ItemLayerInspectingDrawCallbacks(original));
		log.info("[GroundOrder] installed DrawCallbacks proxy wrapping {}", original.getClass());
	}

	@Override
	protected void shutDown()
	{
		clientThread.invoke(() ->
		{
			if (client.getDrawCallbacks() instanceof ItemLayerInspectingDrawCallbacks)
			{
				client.setDrawCallbacks(original);
			}
			original = null;
		});
	}

	private final class ItemLayerInspectingDrawCallbacks implements DrawCallbacks
	{
		private final DrawCallbacks delegate;

		private ItemLayerInspectingDrawCallbacks(DrawCallbacks delegate)
		{
			this.delegate = delegate;
		}

		@Override
		public void draw(Projection projection, Scene scene, Renderable renderable, int orientation, int x, int y, int z, long hash)
		{
			delegate.draw(projection, scene, renderable, orientation, x, y, z, hash);
		}

		@Override
		public void drawScenePaint(Scene scene, SceneTilePaint paint, int plane, int tileX, int tileZ)
		{
			delegate.drawScenePaint(scene, paint, plane, tileX, tileZ);
		}

		@Override
		public void drawSceneTileModel(Scene scene, SceneTileModel model, int tileX, int tileZ)
		{
			delegate.drawSceneTileModel(scene, model, tileX, tileZ);
		}

		@Override
		public void draw(int overlayColor)
		{
			delegate.draw(overlayColor);
		}

		@Override
		public void drawScene(double cameraX, double cameraY, double cameraZ, double cameraPitch, double cameraYaw, int plane)
		{
			delegate.drawScene(cameraX, cameraY, cameraZ, cameraPitch, cameraYaw, plane);
		}

		@Override
		public void postDrawScene()
		{
			delegate.postDrawScene();
		}

		@Override
		public void animate(Texture texture, int diff)
		{
			delegate.animate(texture, diff);
		}

		@Override
		public void loadScene(Scene scene)
		{
			delegate.loadScene(scene);
		}

		@Override
		public void swapScene(Scene scene)
		{
			delegate.swapScene(scene);
		}

		@Override
		public boolean tileInFrustum(Scene scene, float pitchSin, float pitchCos, float yawSin, float yawCos, int cameraX, int cameraY, int cameraZ, int plane, int msx, int msy)
		{
			return delegate.tileInFrustum(scene, pitchSin, pitchCos, yawSin, yawCos, cameraX, cameraY, cameraZ, plane, msx, msy);
		}

		@Override
		public boolean zoneInFrustum(int zoneX, int zoneZ, int maxY, int minY)
		{
			return delegate.zoneInFrustum(zoneX, zoneZ, maxY, minY);
		}

		@Override
		public void loadScene(WorldView worldView, Scene scene)
		{
			delegate.loadScene(worldView, scene);
		}

		@Override
		public void despawnWorldView(WorldView worldView)
		{
			delegate.despawnWorldView(worldView);
		}

		@Override
		public void preSceneDraw(Scene scene, Projection entityProjection, float cameraX, float cameraY, float cameraZ, float cameraPitch, float cameraYaw, int minLevel, int level, int maxLevel, Set<Integer> hideRoofIds)
		{
			delegate.preSceneDraw(scene, entityProjection, cameraX, cameraY, cameraZ, cameraPitch, cameraYaw, minLevel, level, maxLevel, hideRoofIds);
		}

		@Override
		public void preSceneDraw(Scene scene, float cameraX, float cameraY, float cameraZ, float cameraPitch, float cameraYaw, int minLevel, int level, int maxLevel, Set<Integer> hideRoofIds)
		{
			delegate.preSceneDraw(scene, cameraX, cameraY, cameraZ, cameraPitch, cameraYaw, minLevel, level, maxLevel, hideRoofIds);
		}

		@Override
		public void postSceneDraw(Scene scene)
		{
			delegate.postSceneDraw(scene);
		}

		@Override
		public void drawPass(Projection entityProjection, Scene scene, int pass)
		{
			delegate.drawPass(entityProjection, scene, pass);
		}

		@Override
		public void drawZoneOpaque(Projection entityProjection, Scene scene, int zx, int zz)
		{
			delegate.drawZoneOpaque(entityProjection, scene, zx, zz);
		}

		@Override
		public void drawZoneAlpha(Projection entityProjection, Scene scene, int level, int zx, int zz)
		{
			delegate.drawZoneAlpha(entityProjection, scene, level, zx, zz);
		}

		@Override
		public void drawDynamic(Projection worldProjection, Scene scene, TileObject tileObject, Renderable r, Model m, int orient, int x, int y, int z)
		{
			if (tileObject instanceof ItemLayer)
			{
				ItemLayer layer = (ItemLayer) tileObject;
				valueService.drawSlot(layer, r, m, (rr, mm) -> delegate.drawDynamic(worldProjection, scene, tileObject, rr, mm, orient, x, y, z));
				return;
			}
			delegate.drawDynamic(worldProjection, scene, tileObject, r, m, orient, x, y, z);
		}

		@Override
		public void drawDynamic(int renderThreadId, Projection worldProjection, Scene scene, TileObject tileObject, Renderable r, Model m, int orient, int x, int y, int z)
		{
			if (tileObject instanceof ItemLayer)
			{
				ItemLayer layer = (ItemLayer) tileObject;
				valueService.drawSlot(layer, r, m, (rr, mm) -> delegate.drawDynamic(renderThreadId, worldProjection, scene, tileObject, rr, mm, orient, x, y, z));
				return;
			}
			delegate.drawDynamic(renderThreadId, worldProjection, scene, tileObject, r, m, orient, x, y, z);
		}

		@Override
		public void drawTemp(Projection worldProjection, Scene scene, GameObject gameObject, Model m, int orient, int x, int y, int z)
		{
			delegate.drawTemp(worldProjection, scene, gameObject, m, orient, x, y, z);
		}

		@Override
		public void invalidateZone(Scene scene, int zx, int zz)
		{
			delegate.invalidateZone(scene, zx, zz);
		}
	}
}
