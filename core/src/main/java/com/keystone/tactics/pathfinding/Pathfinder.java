package com.keystone.tactics.pathfinding;

import java.util.*;

/**
 * Simple A* pathfinding for grid-based navigation.
 * Finds shortest path from start to goal, avoiding obstacles.
 */
public class Pathfinder {

    /**
     * @param g Cost from start
     * @param h Heuristic to goal
     */
    private record Node(int x, int y, int g, int h, Node parent) implements Comparable<Node> {

        int f() {
            return g + h;
        }

            @Override
            public int compareTo(Node other) {
                return Integer.compare(this.f(), other.f());
            }

            @Override
            public boolean equals(Object obj) {
                if (!(obj instanceof Node other)) return false;
                return this.x == other.x && this.y == other.y;
            }

            @Override
            public int hashCode() {
                return Objects.hash(x, y);
            }
        }

    /**
     * Find path from start to goal using A* algorithm.
     * Note: Currently unused in the codebase. The EnemyAISystem uses findNextStep() instead
     * for turn-by-turn movement. This method is kept for potential future features that may
     * need full path planning (e.g., player movement hints, advanced AI strategies).
     *
     * @param startX Starting X coordinate
     * @param startY Starting Y coordinate
     * @param goalX Goal X coordinate
     * @param goalY Goal Y coordinate
     * @param walkable Function to check if tile is walkable: (x, y) -> boolean
     * @return List of [x,y] coordinates from start to goal, or empty if no path
     */
    public static List<int[]> findPath(int startX, int startY, int goalX, int goalY,
                                       WalkableCheck walkable) {

        PriorityQueue<Node> openSet = new PriorityQueue<>();

        Set<Node> closedSet = new HashSet<>();

        Node start = new Node(startX, startY, 0, manhattan(startX, startY, goalX, goalY), null);
        openSet.add(start);

        while (!openSet.isEmpty()) {
            Node current = openSet.poll();

            if (current.x == goalX && current.y == goalY) {
                return reconstructPath(current);
            }

            closedSet.add(current);

            int[][] directions = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};

            for (int[] dir : directions) {
                int nx = current.x + dir[0];
                int ny = current.y + dir[1];

                if (!walkable.isWalkable(nx, ny)) continue;

                Node neighbor = new Node(nx, ny, current.g + 1,
                                        manhattan(nx, ny, goalX, goalY), current);

                if (closedSet.contains(neighbor)) continue;

                if (!openSet.contains(neighbor)) {
                    openSet.add(neighbor);
                }
            }
        }

        return Collections.emptyList();
    }

    /**
     * Find the next step toward goal from start position.
     *
     * @return [x, y] of next tile to move to, or null if no path
     */
    public static int[] findNextStep(int startX, int startY, int goalX, int goalY,
                                     WalkableCheck walkable) {
        List<int[]> path = findPath(startX, startY, goalX, goalY, walkable);

        if (path.isEmpty() || path.size() < 2) {
            return new int[0];
        }

        return path.get(1);
    }

    /**
     * Manhattan distance heuristic.
     */
    private static int manhattan(int x1, int y1, int x2, int y2) {
        return Math.abs(x2 - x1) + Math.abs(y2 - y1);
    }

    /**
     * Reconstruct path from goal node back to start.
     */
    private static List<int[]> reconstructPath(Node goal) {
        List<int[]> path = new ArrayList<>();
        Node current = goal;

        while (current != null) {
            path.add(new int[]{current.x, current.y});
            current = current.parent;
        }

        Collections.reverse(path);
        return path;
    }

    /**
     * Functional interface for checking if tile is walkable.
     */
    @FunctionalInterface
    public interface WalkableCheck {
        boolean isWalkable(int x, int y);
    }
}

