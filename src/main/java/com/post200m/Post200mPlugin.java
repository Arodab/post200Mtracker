package com.post200m;

import com.google.inject.Provides;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import javax.inject.Inject;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Skill;
import net.runelite.api.events.CommandExecuted;
import net.runelite.api.events.FakeXpDrop;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.QuantityFormatter;

@Slf4j
@PluginDescriptor(
	name = "Post 200M XP Tracker",
	description = "Tracks XP gained in skills that are already at 200M XP",
	tags = {"xp", "200m", "experience", "tracker", "max"}
)
public class Post200mPlugin extends Plugin
{
	private static final String KEY_PREFIX = "xp_";

	@Inject
	private Client client;

	@Inject
	private ConfigManager configManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private EventBus eventBus;

	@Inject
	private Post200mOverlay overlay;

	@Inject
	private Post200mConfig config;

	// XP gained past 200M, persisted per RS profile (character)
	@Getter
	private final Map<Skill, Long> totalXp = new EnumMap<>(Skill.class);

	// XP gained past 200M since login on the current character
	@Getter
	private final Map<Skill, Long> sessionXp = new EnumMap<>(Skill.class);

	private String loadedProfile;

	@Override
	protected void startUp()
	{
		overlayManager.add(overlay);
		if (client.getGameState() == GameState.LOGGED_IN)
		{
			loadTotals();
		}
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		totalXp.clear();
		sessionXp.clear();
		loadedProfile = null;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN)
		{
			loadTotals();
		}
	}

	@Subscribe
	public void onFakeXpDrop(FakeXpDrop event)
	{
		// Fires only for skills already at 200M; the server still reports the
		// xp the action would have given, and this event carries that amount.
		final int xp = event.getXp();
		if (xp <= 0 || client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}

		final Skill skill = event.getSkill();
		sessionXp.merge(skill, (long) xp, Long::sum);
		final long total = totalXp.merge(skill, (long) xp, Long::sum);
		configManager.setRSProfileConfiguration(Post200mConfig.GROUP, KEY_PREFIX + skill.name(), Long.toString(total));
	}

	@Subscribe
	public void onCommandExecuted(CommandExecuted event)
	{
		switch (event.getCommand().toLowerCase())
		{
			case "200m":
				printTotals();
				break;
			case "200mreset":
				reset();
				break;
			case "fakexp":
				if (config.devCommands())
				{
					simulateDrop(event.getArguments());
				}
				break;
		}
	}

	private void loadTotals()
	{
		final String profile = configManager.getRSProfileKey();
		if (Objects.equals(profile, loadedProfile))
		{
			return;
		}

		totalXp.clear();
		sessionXp.clear();
		for (Skill skill : Skill.values())
		{
			final String saved = configManager.getRSProfileConfiguration(Post200mConfig.GROUP, KEY_PREFIX + skill.name());
			if (saved != null)
			{
				try
				{
					final long value = Long.parseLong(saved);
					if (value > 0)
					{
						totalXp.put(skill, value);
					}
				}
				catch (NumberFormatException ex)
				{
					log.debug("Invalid saved xp for {}: {}", skill, saved);
				}
			}
		}
		loadedProfile = profile;
	}

	private void printTotals()
	{
		if (totalXp.isEmpty())
		{
			message("No post-200M XP tracked yet.");
			return;
		}

		long grand = 0;
		for (Map.Entry<Skill, Long> entry : totalXp.entrySet())
		{
			grand += entry.getValue();
			message(entry.getKey().getName() + ": " + QuantityFormatter.formatNumber(entry.getValue()) + " xp past 200M");
		}
		if (totalXp.size() > 1)
		{
			message("Total: " + QuantityFormatter.formatNumber(grand) + " xp past 200M");
		}
	}

	private void reset()
	{
		for (Skill skill : Skill.values())
		{
			configManager.unsetRSProfileConfiguration(Post200mConfig.GROUP, KEY_PREFIX + skill.name());
		}
		totalXp.clear();
		sessionXp.clear();
		message("Post-200M XP totals reset for this character.");
	}

	private void simulateDrop(String[] args)
	{
		if (args.length < 2)
		{
			message("Usage: ::fakexp <skill> <xp>  (e.g. ::fakexp fishing 110)");
			return;
		}

		try
		{
			final Skill skill = Skill.valueOf(args[0].toUpperCase());
			final int xp = Integer.parseInt(args[1]);
			eventBus.post(new FakeXpDrop(skill, xp));
		}
		catch (IllegalArgumentException ex)
		{
			message("Unknown skill or invalid xp amount: " + args[0] + " " + args[1]);
		}
	}

	private void message(String text)
	{
		client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", text, null);
	}

	@Provides
	Post200mConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(Post200mConfig.class);
	}
}
