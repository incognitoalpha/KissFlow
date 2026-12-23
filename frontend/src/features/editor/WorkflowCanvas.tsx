import { useCallback, useEffect, useRef, useState } from 'react'
import ReactFlow, {
  Background,
  Controls,
  applyEdgeChanges,
  applyNodeChanges,
  addEdge,
  type Connection,
  type Edge,
  type EdgeChange,
  type Node,
  type NodeChange,
} from 'reactflow'
import 'reactflow/dist/style.css'
import { nodeTypes } from './nodeTypes'
import type { WorkflowGraph, WorkflowNode } from './types'

interface WorkflowCanvasProps {
  initialGraph?: WorkflowGraph
  onGraphChange?: (graph: WorkflowGraph) => void
  onNodeClick?: (nodeId: string) => void
}

const NODE_TYPES: readonly WorkflowNode['type'][] = ['start', 'task', 'approval', 'decision', 'end']

function normalizeNodeType(type: string | undefined): WorkflowNode['type'] {
  return NODE_TYPES.includes(type as WorkflowNode['type'])
    ? (type as WorkflowNode['type'])
    : 'task'
}

function toFlowNodes(graph?: WorkflowGraph): Node[] {
  return (graph?.nodes ?? []).map((n) => ({
    id: n.id,
    type: n.type,
    position: n.position ?? { x: 100, y: 100 },
    data: { label: n.label, type: n.type },
  }))
}

function toFlowEdges(graph?: WorkflowGraph): Edge[] {
  return (graph?.edges ?? []).map((e, i) => ({
    id: e.id || `e${i}`,
    source: e.source,
    target: e.target,
    label: e.condition,
  }))
}

function toWorkflowGraph(nodes: Node[], edges: Edge[]): WorkflowGraph {
  return {
    nodes: nodes.map((n) => ({
      id: n.id,
      type: normalizeNodeType(n.type),
      label: String(n.data?.label ?? ''),
      position: n.position,
    })),
    edges: edges.map((e) => ({
      id: e.id,
      source: e.source,
      target: e.target,
      condition: typeof e.label === 'string' && e.label.length > 0 ? e.label : undefined,
    })),
  }
}

function sameNodes(a: Node[], b: Node[]): boolean {
  if (a.length !== b.length) return false
  return a.every((node, i) => {
    const other = b[i]
    return (
      node.id === other.id &&
      node.type === other.type &&
      node.data?.label === other.data?.label &&
      node.position.x === other.position.x &&
      node.position.y === other.position.y
    )
  })
}

function sameEdges(a: Edge[], b: Edge[]): boolean {
  if (a.length !== b.length) return false
  return a.every((edge, i) => {
    const other = b[i]
    return (
      edge.id === other.id &&
      edge.source === other.source &&
      edge.target === other.target &&
      edge.label === other.label
    )
  })
}

export default function WorkflowCanvas({ initialGraph, onGraphChange, onNodeClick }: WorkflowCanvasProps) {
  const [nodes, setNodes] = useState<Node[]>(() => toFlowNodes(initialGraph))
  const [edges, setEdges] = useState<Edge[]>(() => toFlowEdges(initialGraph))
  const nodesRef = useRef(nodes)
  const edgesRef = useRef(edges)

  const commit = useCallback(
    (nextNodes: Node[], nextEdges: Edge[], notify: boolean) => {
      nodesRef.current = nextNodes
      edgesRef.current = nextEdges
      setNodes(nextNodes)
      setEdges(nextEdges)
      if (notify) {
        onGraphChange?.(toWorkflowGraph(nextNodes, nextEdges))
      }
    },
    [onGraphChange, setNodes, setEdges]
  )

  // Sync external graph updates (AI generation, node added from toolbar, property edits).
  useEffect(() => {
    if (!initialGraph) return
    const nextNodes = toFlowNodes(initialGraph)
    const nextEdges = toFlowEdges(initialGraph)
    const nodesChanged = !sameNodes(nodesRef.current, nextNodes)
    const edgesChanged = !sameEdges(edgesRef.current, nextEdges)
    if (nodesChanged || edgesChanged) {
      commit(nextNodes, nextEdges, false)
    }
  }, [initialGraph, commit])

  const handleNodesChange = useCallback(
    (changes: NodeChange[]) => {
      const nextNodes = applyNodeChanges(changes, nodesRef.current)
      commit(nextNodes, edgesRef.current, true)
    },
    [commit]
  )

  const handleEdgesChange = useCallback(
    (changes: EdgeChange[]) => {
      const nextEdges = applyEdgeChanges(changes, edgesRef.current)
      commit(nodesRef.current, nextEdges, true)
    },
    [commit]
  )

  const onConnect = useCallback(
    (params: Connection) => {
      const nextEdges = addEdge(params, edgesRef.current)
      commit(nodesRef.current, nextEdges, true)
    },
    [commit]
  )

  return (
    <div style={{ height: '100%', width: '100%' }}>
      <ReactFlow
        nodes={nodes}
        edges={edges}
        nodeTypes={nodeTypes}
        onNodesChange={handleNodesChange}
        onEdgesChange={handleEdgesChange}
        onConnect={onConnect}
        onNodeClick={(_, node) => onNodeClick?.(node.id)}
        fitView
      >
        <Background />
        <Controls />
      </ReactFlow>
    </div>
  )
}
