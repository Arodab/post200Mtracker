package com.post200m;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.Skill;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.ComponentOrientation;
import net.runelite.client.ui.overlay.components.ImageComponent;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.PanelComponent;
import net.runelite.client.ui.overlay.components.SplitComponent;
import net.runelite.client.util.QuantityFormatter;

class Post200mOverlay extends OverlayPanel
{
	private static final int PANEL_WIDTH = 160;
	private static final int ICON_WIDTH = 30;
	private static final Point ICON_TEXT_GAP = new Point(6, 0);
	private static final Color SEPARATOR_COLOR = new Color(255, 255, 255, 40);

	private final Post200mPlugin plugin;
	private final Post200mConfig config;
	private final SkillIconManager skillIconManager;
	private final Map<String, BufferedImage> iconCache = new HashMap<>();

	@Inject
	Post200mOverlay(Post200mPlugin plugin, Post200mConfig config, SkillIconManager skillIconManager)
	{
		super(plugin);
		this.plugin = plugin;
		this.config = config;
		this.skillIconManager = skillIconManager;
		setPosition(OverlayPosition.TOP_LEFT);
		// Vertical breathing room between skill rows
		panelComponent.setGap(new Point(0, 6));
		// Padding inside the box: left, top, right, bottom. The extra bottom
		// keeps the last row's text off the panel edge.
		panelComponent.setBorder(new Rectangle(6, 5, 6, 9));
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.showOverlay())
		{
			return null;
		}

		final List<Skill> skills = plugin.getDisplaySkills();
		if (skills.isEmpty())
		{
			return null;
		}

		final Post200mConfig.OverlayDisplay display = config.overlayDisplay();
		final boolean showGained = display != Post200mConfig.OverlayDisplay.XP_PER_HOUR;
		final boolean showRates = display != Post200mConfig.OverlayDisplay.XP_GAINED;

		panelComponent.setPreferredSize(new Dimension(PANEL_WIDTH, 0));

		int rows = 0;
		for (Skill skill : skills)
		{
			if (!plugin.isSkillOnOverlay(skill))
			{
				continue;
			}

			final long session = plugin.getSessionXp().getOrDefault(skill, 0L);
			final long xpPerHour = showRates ? plugin.getXpPerHour(skill) : -1;

			// XP Tracker style: skill icon on the left, lines beside it
			final PanelComponent lines = new PanelComponent();
			lines.setBackgroundColor(null);
			lines.setBorder(new Rectangle());
			lines.setPreferredSize(new Dimension(PANEL_WIDTH - ICON_WIDTH - ICON_TEXT_GAP.x, 0));

			if (showGained)
			{
				lines.getChildren().add(LineComponent.builder()
					.left("XP Gained:")
					.right(QuantityFormatter.formatNumber(session))
					.build());
			}
			if (showRates)
			{
				// Always show a value, even 0, so rows don't look ragged when a
				// skill hasn't gained XP this session (getXpPerHour returns -1).
				lines.getChildren().add(LineComponent.builder()
					.left("XP/hr:")
					.right(QuantityFormatter.formatNumber(Math.max(0, xpPerHour)))
					.build());
			}

			if (lines.getChildren().isEmpty())
			{
				continue;
			}

			// A faint divider between skills; not before the first row.
			if (rows > 0)
			{
				panelComponent.getChildren().add(new SeparatorComponent(PANEL_WIDTH - 12, SEPARATOR_COLOR));
			}

			final boolean singleLine = lines.getChildren().size() == 1;
			panelComponent.getChildren().add(SplitComponent.builder()
				.first(new ImageComponent(centeredIcon(skill, singleLine)))
				.second(lines)
				.orientation(ComponentOrientation.HORIZONTAL)
				.gap(ICON_TEXT_GAP)
				.build());
			rows++;
		}

		if (rows == 0)
		{
			panelComponent.getChildren().clear();
			return null;
		}

		return super.render(graphics);
	}

	/**
	 * Skill icons vary in width, which would stagger the text columns beside
	 * them. Padding each into a fixed-width canvas centers the icon and keeps
	 * every row's labels and values aligned.
	 */
	private BufferedImage centeredIcon(Skill skill, boolean small)
	{
		return iconCache.computeIfAbsent(skill.name() + small, k ->
		{
			final BufferedImage icon = skillIconManager.getSkillImage(skill, small);
			final BufferedImage padded = new BufferedImage(ICON_WIDTH, icon.getHeight(), BufferedImage.TYPE_INT_ARGB);
			final Graphics2D g = padded.createGraphics();
			g.drawImage(icon, (ICON_WIDTH - icon.getWidth()) / 2, 0, null);
			g.dispose();
			return padded;
		});
	}
}
