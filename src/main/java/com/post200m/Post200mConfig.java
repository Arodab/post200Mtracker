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
		description = "Also show post-200M XP as an on-screen overlay",
		position = 1
	)
	default boolean showOverlay()
	{
		return false;
	}

	@ConfigItem(
		keyName = "overlayDisplay",
		name = "Overlay shows",
		description = "What the on-screen overlay displays for each skill. XP gained is the resettable session counter; all-time totals stay in the side panel",
		position = 2
	)
	default OverlayDisplay overlayDisplay()
	{
		return OverlayDisplay.BOTH;
	}

	enum OverlayDisplay
	{
		XP_GAINED("XP gained"),
		XP_PER_HOUR("XP/hr"),
		BOTH("Both");

		private final String displayName;

		OverlayDisplay(String displayName)
		{
			this.displayName = displayName;
		}

		@Override
		public String toString()
		{
			return displayName;
		}
	}

	@ConfigItem(
		keyName = "showSessionXp",
		name = "Show session XP",
		description = "Also show XP gained this session next to the totals",
		position = 3
	)
	default boolean showSessionXp()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showXpPerHour",
		name = "Show XP/hr",
		description = "Show the XP per hour rate for each skill",
		position = 4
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
		position = 5
	)
	default int pauseRateAfter()
	{
		return 3;
	}
}
