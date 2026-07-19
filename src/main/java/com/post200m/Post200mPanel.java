package com.post200m;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import net.runelite.api.Skill;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.QuantityFormatter;

class Post200mPanel extends PluginPanel
{
	private static final Border ROW_BORDER = new EmptyBorder(6, 8, 6, 8);
	private static final Border DROP_BORDER = new CompoundBorder(
		BorderFactory.createMatteBorder(2, 0, 0, 0, ColorScheme.BRAND_ORANGE),
		new EmptyBorder(4, 8, 6, 8));

	private final Post200mPlugin plugin;
	private final Post200mConfig config;
	private final SkillIconManager skillIconManager;
	private final JPanel skillList = new JPanel(new GridLayout(0, 1, 0, 4));
	// Draggable rows in display order, for hit-testing a drop position
	private final List<JPanel> skillRows = new ArrayList<>();
	// Value labels updated in place each tick, so rows aren't rebuilt
	private final Map<Skill, JLabel> valueLabels = new EnumMap<>(Skill.class);
	private final List<Skill> displayedSkills = new ArrayList<>();

	private JPanel dropTarget;
	private JLabel totalGainedLabel;
	private JLabel totalXpLabel;
	private boolean dragging;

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
	}

	/**
	 * Per-tick update: rewrites the numbers on the existing rows, promoting
	 * to a full rebuild only when the rows themselves need to change.
	 */
	void update()
	{
		SwingUtilities.invokeLater(() ->
		{
			if (!isShowing() || dragging)
			{
				return;
			}

			final long accountXp = plugin.getTotalAccountXp();
			if (!plugin.getDisplaySkills().equals(displayedSkills)
				|| (accountXp > 0) != (totalXpLabel != null))
			{
				refresh();
				return;
			}

			long grand = 0;
			for (Skill skill : displayedSkills)
			{
				final long total = plugin.getTotalXp().getOrDefault(skill, 0L);
				grand += total;
				final JLabel label = valueLabels.get(skill);
				if (label != null)
				{
					label.setText(valueText(total, plugin.getSessionXp().get(skill), plugin.getXpPerHour(skill)));
				}
			}
			if (totalGainedLabel != null)
			{
				totalGainedLabel.setText(valueText(grand, null, -1));
			}
			if (totalXpLabel != null)
			{
				totalXpLabel.setText(valueText(accountXp, null, -1));
			}
		});
	}

	void refresh()
	{
		if (dragging)
		{
			return;
		}

		skillList.removeAll();
		skillRows.clear();
		valueLabels.clear();
		displayedSkills.clear();
		dropTarget = null;
		totalGainedLabel = null;
		totalXpLabel = null;

		final List<Skill> skills = plugin.getDisplaySkills();
		displayedSkills.addAll(skills);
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
				final JPanel row = buildSkillRow(skill, total);
				skillRows.add(row);
				skillList.add(row);
			}
			if (skills.size() > 1)
			{
				totalGainedLabel = buildValueLabel(grand, null, -1);
				skillList.add(buildSummaryRow("Total gained", totalGainedLabel, null));
			}
		}

		final long accountXp = plugin.getTotalAccountXp();
		if (accountXp > 0)
		{
			totalXpLabel = buildValueLabel(accountXp, null, -1);
			skillList.add(buildSummaryRow("Total XP", totalXpLabel,
				"All XP on the account, including everything past 200M"));
		}

		skillList.revalidate();
		skillList.repaint();
	}

	private JPanel buildSkillRow(Skill skill, long total)
	{
		final JPanel row = baseRow();
		row.setToolTipText("Drag to reorder");
		row.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));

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

		final JLabel value = buildValueLabel(total, plugin.getSessionXp().get(skill), plugin.getXpPerHour(skill));
		valueLabels.put(skill, value);
		row.add(value, BorderLayout.EAST);

		// Drag anywhere on the row except the checkbox, which keeps its click
		final DragHandler drag = new DragHandler(skill, row);
		for (Component c : new Component[]{row, west, nameLabel, value})
		{
			c.addMouseListener(drag);
			c.addMouseMotionListener(drag);
		}

		final JMenuItem resetSession = new JMenuItem("Reset " + skill.getName() + " session");
		resetSession.addActionListener(e -> plugin.resetSkillSession(skill));

		final JMenuItem resetRate = new JMenuItem("Reset " + skill.getName() + " XP/hr");
		resetRate.addActionListener(e -> plugin.resetSkillXpPerHour(skill));

		final JPopupMenu menu = new JPopupMenu();
		menu.add(resetSession);
		menu.add(resetRate);
		row.setComponentPopupMenu(menu);

		return row;
	}

	private JPanel buildSummaryRow(String name, JLabel value, String tooltip)
	{
		final JPanel row = baseRow();
		row.setToolTipText(tooltip);

		final JLabel nameLabel = new JLabel(name);
		nameLabel.setForeground(Color.WHITE);
		row.add(nameLabel, BorderLayout.WEST);
		row.add(value, BorderLayout.EAST);
		return row;
	}

	private static JPanel baseRow()
	{
		final JPanel row = new JPanel(new BorderLayout());
		row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		row.setBorder(ROW_BORDER);
		return row;
	}

	private JLabel buildValueLabel(long total, Long session, long xpPerHour)
	{
		final JLabel value = new JLabel(valueText(total, session, xpPerHour), SwingConstants.RIGHT);
		value.setForeground(Color.WHITE);
		value.setInheritsPopupMenu(true);
		return value;
	}

	private String valueText(long total, Long session, long xpPerHour)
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
		return text.toString();
	}

	/**
	 * Index of the skill row under a y coordinate in {@link #skillList} space.
	 */
	private int rowIndexAt(int y)
	{
		for (int i = 0; i < skillRows.size(); i++)
		{
			final JPanel row = skillRows.get(i);
			if (y < row.getY() + row.getHeight())
			{
				return i;
			}
		}
		return skillRows.size() - 1;
	}

	private void setDropTarget(int index)
	{
		final JPanel target = index >= 0 && index < skillRows.size() ? skillRows.get(index) : null;
		if (target == dropTarget)
		{
			return;
		}
		if (dropTarget != null)
		{
			dropTarget.setBorder(ROW_BORDER);
		}
		dropTarget = target;
		if (dropTarget != null)
		{
			dropTarget.setBorder(DROP_BORDER);
		}
	}

	/**
	 * Reorders rows by dragging. The list is rebuilt on drop rather than
	 * during the drag, so the component receiving mouse events stays alive.
	 */
	private class DragHandler extends MouseAdapter
	{
		private final Skill skill;
		private final JPanel row;
		private boolean started;

		DragHandler(Skill skill, JPanel row)
		{
			this.skill = skill;
			this.row = row;
		}

		@Override
		public void mouseDragged(MouseEvent e)
		{
			if (!SwingUtilities.isLeftMouseButton(e))
			{
				return;
			}
			if (!started)
			{
				started = true;
				dragging = true;
				row.setBackground(ColorScheme.DARK_GRAY_HOVER_COLOR);
			}
			setDropTarget(rowIndexAt(toListPoint(e).y));
		}

		@Override
		public void mouseReleased(MouseEvent e)
		{
			if (!started)
			{
				return;
			}
			started = false;
			dragging = false;

			final int target = rowIndexAt(toListPoint(e).y);
			row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
			setDropTarget(-1);
			// No-ops when the row didn't move; otherwise triggers a refresh
			plugin.moveSkillTo(skill, target);
		}

		private Point toListPoint(MouseEvent e)
		{
			return SwingUtilities.convertPoint((Component) e.getSource(), e.getPoint(), skillList);
		}
	}
}
