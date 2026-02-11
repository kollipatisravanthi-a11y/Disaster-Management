package backend;
public class SupplySegmentTree {

    private int[] tree;
    private int n;

    public SupplySegmentTree(int[] supplies) {
        n = supplies.length;
        tree = new int[4 * n];
        build(0, 0, n - 1, supplies);
    }

    private void build(int node, int start, int end, int[] supplies) {
        if (start == end) {
            tree[node] = supplies[start];
            return;
        }

        int mid = (start + end) / 2;
        build(2 * node + 1, start, mid, supplies);
        build(2 * node + 2, mid + 1, end, supplies);

        tree[node] = tree[2 * node + 1] + tree[2 * node + 2];
    }

    // query total supply between time l and r
    public int query(int l, int r) {
        return queryUtil(0, 0, n - 1, l, r);
    }

    private int queryUtil(int node, int start, int end, int l, int r) {
        if (r < start || end < l) return 0;          // no overlap
        if (l <= start && end <= r) return tree[node]; // complete overlap

        int mid = (start + end) / 2;
        return queryUtil(2 * node + 1, start, mid, l, r)
             + queryUtil(2 * node + 2, mid + 1, end, l, r);
    }

    // update supply at a specific time
    public void update(int index, int value) {
        updateUtil(0, 0, n - 1, index, value);
    }

    private void updateUtil(int node, int start, int end, int index, int value) {
        if (start == end) {
            tree[node] = value;
            return;
        }

        int mid = (start + end) / 2;
        if (index <= mid)
            updateUtil(2 * node + 1, start, mid, index, value);
        else
            updateUtil(2 * node + 2, mid + 1, end, index, value);

        tree[node] = tree[2 * node + 1] + tree[2 * node + 2];
    }
}