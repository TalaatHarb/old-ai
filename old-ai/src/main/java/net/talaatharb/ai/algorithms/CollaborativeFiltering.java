package net.talaatharb.ai.algorithms;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class CollaborativeFiltering {
    public record Neighbor(int user, double similarity, int sharedRatings) {}
    public record Recommendation(int item, double score, int contributors) {}
    public record Result(List<Neighbor> neighbors, List<Recommendation> recommendations) {}

    private CollaborativeFiltering() {}

    public static Result recommend(double[][] ratings, int user, int maxNeighbors) {
        validate(ratings);
        if (user < 0 || user >= ratings.length || maxNeighbors < 1 || maxNeighbors >= ratings.length) {
            throw new IllegalArgumentException("Select a valid user and 1 to users-1 neighbors.");
        }
        List<Neighbor> candidates = new ArrayList<>();
        for (int other = 0; other < ratings.length; other++) {
            if (other == user) {
                continue;
            }
            double dot = 0;
            double normUser = 0;
            double normOther = 0;
            int shared = 0;
            for (int item = 0; item < ratings[user].length; item++) {
                double a = ratings[user][item];
                double b = ratings[other][item];
                if (a > 0 && b > 0) {
                    dot += a * b;
                    normUser += a * a;
                    normOther += b * b;
                    shared++;
                }
            }
            if (shared >= 2) {
                candidates.add(new Neighbor(other, dot / Math.sqrt(normUser * normOther), shared));
            }
        }
        List<Neighbor> neighbors = candidates.stream()
                .sorted(Comparator.comparingDouble(Neighbor::similarity).reversed()
                        .thenComparingInt(Neighbor::user))
                .limit(maxNeighbors).toList();
        List<Recommendation> recommendations = new ArrayList<>();
        for (int item = 0; item < ratings[user].length; item++) {
            if (ratings[user][item] != 0) {
                continue;
            }
            double weighted = 0;
            double weight = 0;
            int contributors = 0;
            for (Neighbor neighbor : neighbors) {
                double rating = ratings[neighbor.user][item];
                if (rating > 0) {
                    weighted += neighbor.similarity * rating;
                    weight += neighbor.similarity;
                    contributors++;
                }
            }
            if (weight > 0) {
                recommendations.add(new Recommendation(item, weighted / weight, contributors));
            }
        }
        recommendations.sort(Comparator.comparingDouble(Recommendation::score).reversed()
                .thenComparingInt(Recommendation::item));
        return new Result(neighbors, List.copyOf(recommendations));
    }

    private static void validate(double[][] ratings) {
        if (ratings == null || ratings.length < 2 || ratings.length > 100
                || ratings[0] == null || ratings[0].length == 0 || ratings[0].length > 1000) {
            throw new IllegalArgumentException("Provide a rectangular matrix with 2-100 users and 1-1000 items.");
        }
        for (double[] row : ratings) {
            if (row == null || row.length != ratings[0].length) {
                throw new IllegalArgumentException("Every user must have the same number of item columns.");
            }
            for (double rating : row) {
                if (!Double.isFinite(rating) || (rating != 0 && rating < 1) || rating > 5) {
                    throw new IllegalArgumentException("Ratings must be 0 (missing) or in [1, 5].");
                }
            }
        }
    }
}
