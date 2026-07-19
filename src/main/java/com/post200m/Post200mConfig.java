package com.post200m;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(Post200mConfig.GROUP)
public interface Post200mConfig extends Config
{
	String GROUP = "post200mxp";

	@ConfigItem(
		keyName = "showSidePanel",
		name = "Show side panel",
		description = "Show the post-200M XP panel in the sidebar",
		position = 0
	)
	default boolean showSidePanel()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showOverlay",
		name = "Show overlay",
		description = "Also show the post-200M XP totals as an on-screen overlay",
		position = 1
	)
	default boolean showOverlay()
	{
		return false;
	}

	@ConfigItem(
		keyName = "showSessionXp",
		name = "Show session XP",
		description = "Also show XP gained this session next to the totals",
		position = 2
	)
	default boolean showSessionXp()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showXpPerHour",
		name = "Show XP/hr",
		description = "Show the XP per hour rate for each skill in the side panel",
		position = 3
	)
	default boolean showXpPerHour()
	{
		return true;
	}

	@Range(min = 1, max = 60)
	@Units(Units.MINUTES)
	@ConfigItem(
		keyName = "pauseRateAfter",
		name = "Pause rate after",
		description = "Stop counting time towards XP/hr after this long without gaining XP",
		position = 4
	)
	default int pauseRateAfter()
	{
		return 3;
	}
}
