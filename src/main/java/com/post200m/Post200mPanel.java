package com.post200m;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import net.runelite.api.Skill;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.QuantityFormatter;

class Post200mPanel extends PluginPanel
{
	private final Post200mPlugin plugin;
	private final Post200mConfig config;
	private final JPanel skillList = new JPanel(new GridLayout(0, 1, 0, 4));
	// Keeps the XP/hr display ticking between drops while the panel is open
	private final Timer updateTimer = new Timer(1000, e -> refresh());

	Post200mPanel(Post200mPlugin plugin, Post200mConfig config)
	{
		this.plugin = plugin;
		this.config = config;

		setBorder(new EmptyBorder(10, 10, 10, 10));
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		setLayout(new BorderLayout(0, 10));

		final JLabel title = new JLabel("Post-200M XP");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);
		add(title, BorderLayout.NORTH);

		skillList.setBackground(ColorScheme.DARK_GRAY_COLOR);
		add(skillList, BorderLayout.CENTER);

		final JButton reset = new JButton("Reset totals");
		reset.addActionListener(e ->
		{
			final int result = JOptionPane.showConfirmDialog(this,
				"Reset all post-200M XP totals for this character?",
				"Reset totals", JOptionPane.YES_NO_OPTION);
			if (result == JOptionPane.YES_OPTION)
			{
				plugin.requestReset();
			}
		});
		add(reset, BorderLayout.SOUTH);

		refresh();
	}

	@Override
	public void onActivate()
	{
		refresh();
		updateTimer.start();
	}

	@Override
	public void onDeactivate()
	{
		updateTimer.stop();
	}

	void stopTimer()
	{
		updateTimer.stop();
	}

	void refresh()
	{
		skillList.removeAll();

		final Map<Skill, Long> totals = plugin.getTotalXp();
		if (totals.isEmpty())
		{
			final JLabel empty = new JLabel("<html>No post-200M XP tracked yet. Gain XP in a skill at 200M and it will show up here.</html>");
			empty.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
			skillList.add(empty);
		}
		else
		{
			long grand = 0;
			for (Map.Entry<Skill, Long> entry : totals.entrySet())
			{
				final Skill skill = entry.getKey();
				grand += entry.getValue();
				skillList.add(buildRow(skill.getName(), entry.getValue(),
					plugin.getSessionXp().get(skill), plugin.getXpPerHour(skill)));
			}
			if (totals.size() > 1)
			{
				skillList.add(buildRow("Total", grand, null, -1));
			}
		}

		skillList.revalidate();
		skillList.repaint();
	}

	private JPanel buildRow(String name, long total, Long session, long xpPerHour)
	{
		final JPanel row = new JPanel(new BorderLayout());
		row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		row.setBorder(new EmptyBorder(6, 8, 6, 8));

		final JLabel nameLabel = new JLabel(name);
		nameLabel.setForeground(Color.WHITE);
		row.add(nameLabel, BorderLayout.WEST);

		final StringBuilder text = new StringBuilder("<html><div align='right'>")
			.append(QuantityFormatter.formatNumber(total));
		if (config.showSessionXp() && session != null && session > 0)
		{
			text.append(" <font color='#a0a0a0'>(+")
				.append(QuantityFormatter.formatNumber(session))
				.append(")</font>");
		}
		if (config.showXpPerHour() && xpPerHour >= 0)
		{
			text.append("<br><font color='#77c9a0'>")
				.append(QuantityFormatter.formatNumber(xpPerHour))
				.append(" xp/hr</font>");
		}
		text.append("</div></html>");

		final JLabel value = new JLabel(text.toString(), SwingConstants.RIGHT);
		value.setForeground(Color.WHITE);
		row.add(value, BorderLayout.EAST);
		return row;
	}
}
