package com.tus.daihinmin.engine.ai;

import com.tus.daihinmin.engine.Move;

import java.util.ArrayList;
import java.util.List;

/**
 * MCTS用のノード
 */
public class MCTSNode {
    private final MCTSNode parent;
    private final Move move; // このノードに至る手（rootの場合null）
    private final List<MCTSNode> children;
    
    private int visits;
    private double wins; // このプレイヤー視点での勝利数
    
    public MCTSNode(MCTSNode parent, Move move) {
        this.parent = parent;
        this.move = move;
        this.children = new ArrayList<>();
        this.visits = 0;
        this.wins = 0.0;
    }

    /**
     * UCB1値を計算（Upper Confidence Bound）
     */
    public double getUCB1(double explorationConstant) {
        if (visits == 0) {
            return Double.MAX_VALUE; // 未訪問ノードは優先
        }
        
        double exploitation = wins / visits;
        double exploration = explorationConstant * Math.sqrt(Math.log(parent.visits) / visits);
        return exploitation + exploration;
    }

    /**
     * 子ノードを追加
     */
    public void addChild(MCTSNode child) {
        children.add(child);
    }

    /**
     * 最もUCB1が高い子ノードを選択
     */
    public MCTSNode selectBestChild(double explorationConstant) {
        MCTSNode best = null;
        double bestValue = Double.NEGATIVE_INFINITY;
        
        for (MCTSNode child : children) {
            double ucb1 = child.getUCB1(explorationConstant);
            if (ucb1 > bestValue) {
                bestValue = ucb1;
                best = child;
            }
        }
        
        return best;
    }

    /**
     * 最も訪問数が多い子ノードを選択（最終決定用）
     */
    public MCTSNode getMostVisitedChild() {
        MCTSNode best = null;
        int maxVisits = -1;
        
        for (MCTSNode child : children) {
            if (child.visits > maxVisits) {
                maxVisits = child.visits;
                best = child;
            }
        }
        
        return best;
    }

    /**
     * バックプロパゲーション（結果を伝播）
     */
    public void backpropagate(double result) {
        this.visits++;
        this.wins += result;
        
        if (parent != null) {
            parent.backpropagate(result);
        }
    }

    // Getters
    public MCTSNode getParent() {
        return parent;
    }

    public Move getMove() {
        return move;
    }

    public List<MCTSNode> getChildren() {
        return children;
    }

    public int getVisits() {
        return visits;
    }

    public double getWins() {
        return wins;
    }

    public boolean isLeaf() {
        return children.isEmpty();
    }
}