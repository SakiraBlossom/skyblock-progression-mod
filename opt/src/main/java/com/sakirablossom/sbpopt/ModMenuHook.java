package com.sakirablossom.sbpopt;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** When Mod Menu is installed, its gear button for this mod opens the settings page. This class is only loaded by Mod Menu. */
public final class ModMenuHook implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return parent -> { OptScreen page = new OptScreen(); page.back = parent; return page; };
	}
}
