package com.post200m;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(Post200mConfig.GROUP)
public interface Post200mConfig extends Config
{
	String GROUP = "post200mxp";

	@ConfigItem(
		keyName = "showOverlay",
		name = "Show overlay",
		description = "Show the post-200M XP totals overlay",
		position = 0
	)
	default boolean showOverlay()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showSessionXp",
		name = "Show session XP",
		description = "Also show XP gained this session next to the totals",
		position = 1
	)
	default boolean showSessionXp()
	{
		return true;
	}

	@ConfigItem(
		keyName = "devCommands",
		name = "Enable ::fakexp test command",
		description = "Allows ::fakexp <skill> <xp> to simulate a fake XP drop, for testing without a 200M skill",
		position = 2
	)
	default boolean devCommands()
	{
		return false;
	}
}
