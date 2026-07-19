package com.post200m;

import com.google.inject.Provides;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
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
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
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
	private ClientToolbar clientToolbar;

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

	// Active-time tracking per skill for XP/hr, mirroring the built-in XP
	// Tracker: time between drops counts as active only up to the pause cutoff
	private final Map<Skill, RateTimer> rateTimers = new EnumMap<>(Skill.class);

	private static class RateTimer
	{
		long lastDrop;
		long activeMillis;

		RateTimer(long now)
		{
			lastDrop = now;
		}
	}

	private Post200mPanel panel;
	private NavigationButton navButton;
	private boolean navAdded;
	private String loadedProfile;

	@Override
	protected void startUp()
	{
		panel = new Post200mPanel(this, config);
		navButton = NavigationButton.builder()
			.tooltip("Post 200M XP Tracker")
			.icon(createIcon())
			.priority(6)
			.panel(panel)
			.build();

		overlayManager.add(overlay);
		updateNavButton();

		if (client.getGameState() == GameState.LOGGED_IN)
		{
			loadTotals();
		}
		refreshPanel();
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		if (navAdded)
		{
			clientToolbar.removeNavigation(navButton);
			navAdded = false;
		}
		if (panel != null)
		{
			panel.stopTimer();
		}
		panel = null;
		navButton = null;
		totalXp.clear();
		sessionXp.clear();
		rateTimers.clear();
		loadedProfile = null;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN)
		{
			loadTotals();
			refreshPanel();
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
		final long now = System.currentTimeMillis();
		final RateTimer timer = rateTimers.computeIfAbsent(skill, k -> new RateTimer(now));
		timer.activeMillis += Math.min(now - timer.lastDrop, pauseMillis());
		timer.lastDrop = now;

		sessionXp.merge(skill, (long) xp, Long::sum);
		final long total = totalXp.merge(skill, (long) xp, Long::sum);
		configManager.setRSProfileConfiguration(Post200mConfig.GROUP, KEY_PREFIX + skill.name(), Long.toString(total));
		refreshPanel();
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (Post200mConfig.GROUP.equals(event.getGroup()) && "showSidePanel".equals(event.getKey()))
		{
			updateNavButton();
		}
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
				reset(true);
				break;
		}
	}

	void requestReset()
	{
		reset(false);
	}

	/**
	 * XP per hour for a skill this session, or -1 if there is not enough
	 * data yet to compute a meaningful rate.
	 */
	long getXpPerHour(Skill skill)
	{
		final Long xp = sessionXp.get(skill);
		final RateTimer timer = rateTimers.get(skill);
		if (xp == null || timer == null)
		{
			return -1;
		}

		final long active = timer.activeMillis
			+ Math.min(System.currentTimeMillis() - timer.lastDrop, pauseMillis());
		if (active < 10_000)
		{
			return -1;
		}
		return xp * 3_600_000L / active;
	}

	private long pauseMillis()
	{
		return config.pauseRateAfter() * 60_000L;
	}

	private void updateNavButton()
	{
		if (config.showSidePanel() && !navAdded)
		{
			clientToolbar.addNavigation(navButton);
			navAdded = true;
		}
		else if (!config.showSidePanel() && navAdded)
		{
			clientToolbar.removeNavigation(navButton);
			navAdded = false;
		}
	}

	private void refreshPanel()
	{
		final Post200mPanel p = panel;
		if (p != null)
		{
			SwingUtilities.invokeLater(p::refresh);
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
		rateTimers.clear();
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

	private void reset(boolean announce)
	{
		for (Skill skill : Skill.values())
		{
			configManager.unsetRSProfileConfiguration(Post200mConfig.GROUP, KEY_PREFIX + skill.name());
		}
		totalXp.clear();
		sessionXp.clear();
		rateTimers.clear();
		refreshPanel();
		if (announce)
		{
			message("Post-200M XP totals reset for this character.");
		}
	}

	private void message(String text)
	{
		client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", text, null);
	}

	private static BufferedImage createIcon()
	{
		final BufferedImage img = new BufferedImage(24, 24, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setColor(new Color(255, 152, 31));
		g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
		final FontMetrics fm = g.getFontMetrics();
		g.drawString("200", (24 - fm.stringWidth("200")) / 2, 10);
		g.drawString("M+", (24 - fm.stringWidth("M+")) / 2, 21);
		g.dispose();
		return img;
	}

	@Provides
	Post200mConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(Post200mConfig.class);
	}
}
