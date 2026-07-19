package com.post200m;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.Skill;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;
import net.runelite.client.util.QuantityFormatter;

class Post200mOverlay extends OverlayPanel
{
	private final Post200mPlugin plugin;
	private final Post200mConfig config;

	@Inject
	Post200mOverlay(Post200mPlugin plugin, Post200mConfig config)
	{
		super(plugin);
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.TOP_LEFT);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.showOverlay())
		{
			return null;
		}

		final Map<Skill, Long> totals = plugin.getTotalXp();
		if (totals.isEmpty())
		{
			return null;
		}

		panelComponent.getChildren().add(TitleComponent.builder()
			.text("Post-200M XP")
			.build());

		long grand = 0;
		for (Map.Entry<Skill, Long> entry : totals.entrySet())
		{
			final Skill skill = entry.getKey();
			final long total = entry.getValue();
			grand += total;

			String right = QuantityFormatter.formatNumber(total);
			if (config.showSessionXp())
			{
				final Long session = plugin.getSessionXp().get(skill);
				if (session != null)
				{
					right += " (+" + QuantityFormatter.formatNumber(session) + ")";
				}
			}

			panelComponent.getChildren().add(LineComponent.builder()
				.left(skill.getName())
				.right(right)
				.build());
		}

		if (totals.size() > 1)
		{
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Total")
				.right(QuantityFormatter.formatNumber(grand))
				.build());
		}

		return super.render(graphics);
	}
}
