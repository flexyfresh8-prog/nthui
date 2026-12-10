package dev.nth.client.ui.owo;
import dev.nth.client.ui.Render;
import dev.nth.client.ui.Theme;
import io.wispforest.owo.ui.core.Surface;

/** Crimson surfaces via NTH's cached renderer; OwoUIDrawContext IS-A DrawContext. */
public final class NthSurface {
    public static Surface panel() {
        return (ctx, c) -> {
            Render.roundRect(ctx, c.x() - 3, c.y() + 1, c.width() + 6, c.height() + 6, 20, Theme.SHADOW);
            Render.roundRect(ctx, c.x(), c.y(), c.width(), c.height(), Theme.R_PANEL, Theme.PANEL_BORDER);
            ctx.getMatrices().push();
            ctx.getMatrices().translate(c.x(), c.y(), 0);
            Render.panel(ctx);
            if (dev.nth.client.NthClient.get().config().particles) {
                Render.scissorPush(ctx, 1, 1, Theme.W - 2, Theme.H - 2);
                Render.particles(ctx);
                Render.scissorPop(ctx);
            }
            ctx.getMatrices().pop();
        };
    }
    public static Surface card() { return (ctx, c) -> Render.card(ctx, c.x(), c.y(), c.width(), c.height(), Theme.R_CARD, Theme.CARD, Theme.BORDER); }
    public static Surface cardHi() { return (ctx, c) -> Render.card(ctx, c.x(), c.y(), c.width(), c.height(), Theme.R_CARD, Theme.CARD_HI, Theme.BORDER_HI); }
    private NthSurface() {}
}
