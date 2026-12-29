package com.justgoatthings.client;

import com.justgoatthings.config.JustGoatThingsConfig;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.shedaniel.autoconfig.AutoConfigClient;

/**
 * Client-only ModMenu entrypoint.
 *
 * <p>The config screen belongs to the client. In singleplayer / an integrated server the client
 * and server share the same JVM and AutoConfig holder, so edits affect the local server. On a
 * dedicated server this screen edits only this client's config/justgoatthings.json; the server's
 * config must be changed on the server side (for example via its config file and a reload).</p>
 */
public final class JustGoatThingsModMenuIntegration implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		// Cloth Config 26.3 exposes screen creation through AutoConfigClient, not AutoConfig.
		return parent -> AutoConfigClient.getConfigScreen(JustGoatThingsConfig.class, parent).get();
	}
}
