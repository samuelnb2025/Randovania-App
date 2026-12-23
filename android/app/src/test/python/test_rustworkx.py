import unittest

from rustworkx import PyDiGraph, dijkstra_shortest_path_lengths, strongly_connected_components


class RustworkxCompatibilityTests(unittest.TestCase):
    def setUp(self):
        self.graph = PyDiGraph()
        self.graph.add_nodes_from(range(4))

    def test_shortest_path_costs(self):
        self.graph.add_edge(0, 1, (0, 1, 2))
        self.graph.add_edge(1, 2, (1, 2, 3))
        self.graph.add_edge(0, 2, (0, 2, 10))

        distances = dijkstra_shortest_path_lengths(
            self.graph,
            0,
            edge_cost_fn=lambda edge: edge[2],
        )

        self.assertEqual(distances, {0: 0, 1: 2, 2: 5})

    def test_components_include_cycles_and_isolated_nodes(self):
        self.graph.add_edge(0, 1, None)
        self.graph.add_edge(0, 2, None)
        self.graph.add_edge(1, 2, None)
        self.graph.add_edge(2, 1, None)

        components = strongly_connected_components(self.graph)

        self.assertIn({0}, components)
        self.assertIn({1, 2}, components)
        self.assertIn({3}, components)

    def test_copy_has_independent_edges(self):
        self.graph.add_edge(0, 1, "original")
        duplicate = self.graph.copy()
        duplicate.remove_edge(0, 1)

        self.assertTrue(self.graph.has_edge(0, 1))
        self.assertFalse(duplicate.has_edge(0, 1))


if __name__ == "__main__":
    unittest.main()
