import { Handle, Position } from 'reactflow'

const nodeStyles: Record<string, React.CSSProperties> = {
  start: { background: '#22c55e', color: 'white', padding: '10px 20px', borderRadius: 8 },
  task: { background: '#3b82f6', color: 'white', padding: '10px 20px', borderRadius: 8 },
  approval: { background: '#f97316', color: 'white', padding: '10px 20px', borderRadius: 8 },
  decision: { background: '#eab308', color: 'white', padding: '10px 20px', borderRadius: 8 },
  end: { background: '#ef4444', color: 'white', padding: '10px 20px', borderRadius: 8 },
}

export function CustomNode({ data }: { data: { label: string; type: string } }) {
  return (
    <div style={nodeStyles[data.type] || {}}>
      {data.type !== 'start' && <Handle type="target" position={Position.Top} />}
      <div>{data.label}</div>
      {data.type !== 'end' && <Handle type="source" position={Position.Bottom} />}
    </div>
  )
}

export const nodeTypes = {
  start: CustomNode,
  task: CustomNode,
  approval: CustomNode,
  decision: CustomNode,
  end: CustomNode,
}
