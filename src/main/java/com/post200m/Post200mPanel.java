package com.post200m;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import net.runelite.api.Skill;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.QuantityFormatter;

class Post200mPanel extends PluginPanel
{
	private final Post200mPlugin plugin;
	private final Post200mConfig config;
	private final SkillIconManager skillIconManager;
	private final JPanel skillList = new JPanel(new GridLayout(0, 1, 0, 4));
	// Keeps the XP/hr display ticking between drops while the panel is open
	private final Timer updateTimer = new Timer(1000, e -> refresh());

	Post200mPanel(Post200mPlugin plugin, Post200mConfig config, SkillIconManager skillIconManager)
	{
		this.plugin = plugin;
		this.config = config;
		this.skillIconManager = skillIconManager;

		setBorder(new EmptyBorder(10, 10, 10, 10));
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		setLayout(new BorderLayout(0, 10));

		final JLabel title = new JLabel("Post-200M XP");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);
		add(title, BorderLayout.NORTH);

		skillList.setBackground(ColorScheme.DARK_GRAY_COLOR);
		add(skillList, BorderLayout.CENTER);

		final JButton resetSession = new JButton("Reset session");
		resetSession.setToolTipText("Reset the session XP shown on the overlay; all-time totals are never touched");
		resetSession.addActionListener(e -> plugin.resetSession());

		final JButton resetRate = new JButton("Reset XP/hr");
		resetRate.addActionListener(e -> plugin.resetXpPerHour());

		final JPanel buttons = new JPanel(new GridLayout(1, 2, 6, 0));
		buttons.setBackground(ColorScheme.DARK_GRAY_COLOR);
		buttons.add(resetSession);
		buttons.add(resetRate);
		add(buttons, BorderLayout.SOUTH);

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

		final List<Skill> skills = plugin.getDisplaySkills();
		if (skills.isEmpty())
		{
			final JLabel empty = new JLabel("<html>No post-200M XP tracked yet. Gain XP in a skill at 200M and it will show up here.</html>");
			empty.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
			skillList.add(empty);
		}
		else
		{
			long grand = 0;
			for (Skill skill : skills)
			{
				final long total = plugin.getTotalXp().getOrDefault(skill, 0L);
				grand += total;
				skillList.add(buildSkillRow(skill, total));
			}
			if (skills.size() > 1)
			{
				skillList.add(buildTotalRow(grand));
			}
		}

		skillList.revalidate();
		skillList.repaint();
	}

	private JPanel buildSkillRow(Skill skill, long total)
	{
		final JPanel row = baseRow();

		final JCheckBox overlayToggle = new JCheckBox();
		overlayToggle.setSelected(plugin.isSkillOnOverlay(skill));
		overlayToggle.setToolTipText("Show " + skill.getName() + " on the overlay");
		overlayToggle.setOpaque(false);
		overlayToggle.setInheritsPopupMenu(true);
		overlayToggle.addActionListener(e -> plugin.setSkillOnOverlay(skill, overlayToggle.isSelected()));

		final JLabel nameLabel = new JLabel(skill.getName());
		nameLabel.setForeground(Color.WHITE);
		nameLabel.setIcon(new ImageIcon(skillIconManager.getSkillImage(skill, true)));
		nameLabel.setIconTextGap(6);
		nameLabel.setInheritsPopupMenu(true);

		final JPanel west = new JPanel(new BorderLayout(4, 0));
		west.setOpaque(false);
		west.setInheritsPopupMenu(true);
		west.add(overlayToggle, BorderLayout.WEST);
		west.add(nameLabel, BorderLayout.CENTER);
		row.add(west, BorderLayout.WEST);

		row.add(buildValueLabel(total, plugin.getSessionXp().get(skill), plugin.getXpPerHour(skill)), BorderLayout.EAST);

		final JMenuItem moveUp = new JMenuItem("Move up");
		moveUp.addActionListener(e -> plugin.moveSkill(skill, -1));

		final JMenuItem moveDown = new JMenuItem("Move down");
		moveDown.addActionListener(e -> plugin.moveSkill(skill, 1));

		final JMenuItem resetSession = new JMenuItem("Reset " + skill.getName() + " session");
		resetSession.addActionListener(e -> plugin.resetSkillSession(skill));

		final JMenuItem resetRate = new JMenuItem("Reset " + skill.getName() + " XP/hr");
		resetRate.addActionListener(e -> plugin.resetSkillXpPerHour(skill));

		final JPopupMenu menu = new JPopupMenu();
		menu.add(moveUp);
		menu.add(moveDown);
		menu.addSeparator();
		menu.add(resetSession);
		menu.add(resetRate);
		row.setComponentPopupMenu(menu);

		return row;
	}

	private JPanel buildTotalRow(long grand)
	{
		final JPanel row = baseRow();

		final JLabel nameLabel = new JLabel("Total");
		nameLabel.setForeground(Color.WHITE);
		row.add(nameLabel, BorderLayout.WEST);

		row.add(buildValueLabel(grand, null, -1), BorderLayout.EAST);
		return row;
	}

	private static JPanel baseRow()
	{
		final JPanel row = new JPanel(new BorderLayout());
		row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		row.setBorder(new EmptyBorder(6, 8, 6, 8));
		return row;
	}

	private JLabel buildValueLabel(long total, Long session, long xpPerHour)
	{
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
		value.setInheritsPopupMenu(true);
		return value;
	}
}
