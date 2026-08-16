package com.post200m;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import net.runelite.client.ui.overlay.components.LayoutableRenderableEntity;

/**
 * A thin horizontal line used to separate skill rows in the overlay. RuneLite's
 * component set has no divider, so this is the minimal LayoutableRenderableEntity
 * that PanelComponent can lay out like any other child.
 */
class SeparatorComponent implements LayoutableRenderableEntity
{
	private final int width;
	private final Color color;
	private Point preferredLocation = new Point();
	private final Rectangle bounds = new Rectangle();

	SeparatorComponent(int width, Color color)
	{
		this.width = width;
		this.color = color;
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		graphics.setColor(color);
		graphics.drawLine(preferredLocation.x, preferredLocation.y, preferredLocation.x + width, preferredLocation.y);

		final Dimension dimension = new Dimension(width, 1);
		bounds.setLocation(preferredLocation);
		bounds.setSize(dimension);
		return dimension;
	}

	@Override
	public Rectangle getBounds()
	{
		return bounds;
	}

	@Override
	public void setPreferredLocation(Point position)
	{
		this.preferredLocation = position;
	}

	@Override
	public void setPreferredSize(Dimension dimension)
	{
		// Fixed width; nothing to do.
	}
}
