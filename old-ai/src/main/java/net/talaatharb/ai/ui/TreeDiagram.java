package net.talaatharb.ai.ui;

import java.util.Locale;
import javafx.scene.canvas.Canvas;
import javafx.scene.paint.Color;
import net.talaatharb.ai.algorithms.DecisionTrees.Node;

final class TreeDiagram extends Canvas {
    private static final double NODE_WIDTH = 130;
    private static final double ROW = 90;

    TreeDiagram() {
        super(750, 200);
    }

    void show(Node tree) {
        setWidth(Math.max(750, leaves(tree) * (NODE_WIDTH + 12)));
        setHeight((depth(tree) + 1) * ROW);
        var g = getGraphicsContext2D();
        g.clearRect(0, 0, getWidth(), getHeight());
        draw(tree, 0, getWidth(), 0);
    }

    private void draw(Node node, double left, double right, int level) {
        var g = getGraphicsContext2D();
        double x = (left + right) / 2;
        double y = level * ROW + 10;
        if (!node.leaf()) {
            double split = left + (right - left) * leaves(node.left()) / leaves(node);
            double childY = (level + 1) * ROW + 10;
            g.setStroke(Color.SLATEGRAY);
            g.setLineWidth(1.5);
            g.strokeLine(x, y + 58, (left + split) / 2, childY);
            g.strokeLine(x, y + 58, (split + right) / 2, childY);
            draw(node.left(), left, split, level + 1);
            draw(node.right(), split, right, level + 1);
        }
        g.setFill(node.leaf() ? (node.prediction() == 1 ? Color.LIGHTBLUE : Color.MISTYROSE) : Color.BEIGE);
        g.fillRoundRect(x - NODE_WIDTH / 2, y, NODE_WIDTH, 58, 8, 8);
        g.setStroke(Color.SLATEGRAY);
        g.strokeRoundRect(x - NODE_WIDTH / 2, y, NODE_WIDTH, 58, 8, 8);
        g.setFill(Color.web("#0f172a"));
        String title = node.leaf() ? "Class " + node.prediction()
                : String.format(Locale.ROOT, "%s <= %.3f", node.feature() == 0 ? "x" : "y", node.threshold());
        g.fillText(title, x - 56, y + 18);
        g.fillText(String.format(Locale.ROOT, "n=%d  Gini=%.3f", node.samples(), node.impurity()),
                x - 56, y + 36);
        if (!node.leaf()) {
            g.fillText("left: yes / right: no", x - 56, y + 51);
        }
    }

    private static int leaves(Node node) {
        return node.leaf() ? 1 : leaves(node.left()) + leaves(node.right());
    }

    private static int depth(Node node) {
        return node.leaf() ? 0 : 1 + Math.max(depth(node.left()), depth(node.right()));
    }
}
