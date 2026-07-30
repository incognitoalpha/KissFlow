import { useCallback } from 'react'
import ReactFlow, {
  Background,
  Controls,
  addEdge,
  useNodesState,
  useEdgesState,
  Connection,
  Edge,
  Node,
} from 'reactflow'
import 'reactflow/dist/style.css'
import { nodeTypes } from './CustomNode'
import type { WorkflowGraph } from './types'

interface WorkflowCanvasProps {
  initialGraph?: WorkflowGraph
  onGraphChange?: (graph: WorkflowGraph) => void
  onNodeClick?: (nodeId: string) => void
}

export default function WorkflowCanvas({ initialGraph, onGraphChange, onNodeClick }: WorkflowCanvasProps) {
  const [nodes, setNodes, onNodesChange] = useNodesState(
    initialGraph?.nodes.map(n => ({
      id: n.id,
      type: n.type,
      position: n.position || { x: 100, y: 100 },
      data: { label: n.label, type: n.type },
    })) || []
  )

  const [edges, setEdges, onEdgesChange] = useEdgesState(
    initialGraph?.edges.map((e, i) => ({
      id: e.id || `e${i}`,
      source: e.source,
      target: e.target,
      label: e.condition,
    })) || []
  )

  const onConnect = useCallback(
    (params: Connection | Edge) => {
      setEdges((eds) => addEdge(params, eds))
      notifyChange(nodes, [...edges, params as Edge])
    },
    [nodes, edges]
  )

  const notifyChange = (updatedNodes: Node[], updatedEdges: Edge[]) => {
    if (onGraphChange) {
      const graph: WorkflowGraph = {
        nodes: updatedNodes.map(n => ({
          id: n.id,
          type: n.type as any,
          label: n.data.label,
          position: n.position,
        })),
        edges: updatedEdges.map(e => ({
          source: e.source,
          target: e.target,
          condition: e.label as string,
        })),
      }
      onGraphChange(graph)
    }
  }

  return (
    <div style={{ height: '100%', width: '100%' }}>
      <ReactFlow
        nodes={nodes}
        edges={edges}
        nodeTypes={nodeTypes}
        onNodesChange={(changes) => {
          onNodesChange(changes)
          setTimeout(() => notifyChange(nodes, edges), 0)
        }}
        onEdgesChange={(changes) => {
          onEdgesChange(changes)
          setTimeout(() => notifyChange(nodes, edges), 0)
        }}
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
