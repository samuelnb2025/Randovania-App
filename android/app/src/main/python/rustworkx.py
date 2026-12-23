import heapq


class PyDiGraph:
    def __init__(self):
        self.nodes = []
        self.edges = {}
        self.adjacency = []

    def add_nodes_from(self, nodes):
        values = list(nodes)
        self.nodes.extend(values)
        self.adjacency.extend([] for _ in values)

    def add_edge(self, source, target, data):
        self.edges.setdefault((source, target), []).append(data)
        self.adjacency[source].append(target)

    def remove_edge(self, source, target):
        del self.edges[(source, target)]
        self.adjacency[source].remove(target)

    def has_edge(self, source, target):
        return (source, target) in self.edges

    def get_edge_data(self, source, target):
        return self.edges[(source, target)][-1]

    def copy(self):
        duplicate = PyDiGraph()
        duplicate.nodes = self.nodes.copy()
        duplicate.edges = {key: values.copy() for key, values in self.edges.items()}
        duplicate.adjacency = [neighbors.copy() for neighbors in self.adjacency]
        return duplicate


def dijkstra_shortest_path_lengths(graph, source, edge_cost_fn):
    distances = {source: 0}
    pending = [(0, source)]

    while pending:
        distance, node = heapq.heappop(pending)
        if distance != distances[node]:
            continue
        for target in graph.adjacency[node]:
            for edge_data in graph.edges[(node, target)]:
                candidate = distance + edge_cost_fn(edge_data)
                if candidate < distances.get(target, float("inf")):
                    distances[target] = candidate
                    heapq.heappush(pending, (candidate, target))

    return distances


def strongly_connected_components(graph):
    reverse_adjacency = [[] for _ in graph.nodes]
    for source, neighbors in enumerate(graph.adjacency):
        for target in neighbors:
            reverse_adjacency[target].append(source)

    visited = set()
    order = []
    for start in range(len(graph.nodes)):
        if start in visited:
            continue
        visited.add(start)
        pending = [(start, 0)]
        while pending:
            node, neighbor_index = pending[-1]
            if neighbor_index == len(graph.adjacency[node]):
                order.append(node)
                pending.pop()
                continue
            neighbor = graph.adjacency[node][neighbor_index]
            pending[-1] = (node, neighbor_index + 1)
            if neighbor not in visited:
                visited.add(neighbor)
                pending.append((neighbor, 0))

    visited.clear()
    components = []
    for start in reversed(order):
        if start in visited:
            continue
        component = set()
        pending = [start]
        visited.add(start)
        while pending:
            node = pending.pop()
            component.add(node)
            for neighbor in reverse_adjacency[node]:
                if neighbor not in visited:
                    visited.add(neighbor)
                    pending.append(neighbor)
        components.append(component)

    return components
