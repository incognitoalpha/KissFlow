import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import WorkflowCanvas from './WorkflowCanvas'
import NodePropertiesPanel from './NodePropertiesPanel'
import { getErrorMessage } from '@/api/error'
import { workflowApi } from '@/api/workflow'
import { aiApi } from '@/api/ai'
import type { WorkflowGraph, WorkflowNode } from './types'

const nodeTemplates: ReadonlyArray<{ type: WorkflowNode['type']; label: string }> = [
  { type: 'start', label: 'Start' },
  { type: 'task', label: 'Task' },
  { type: 'approval', label: 'Approval' },
  { type: 'decision', label: 'Decision' },
  { type: 'end', label: 'End' },
]

export default function WorkflowEditorPage() {
  const [graph, setGraph] = useState<WorkflowGraph>({ nodes: [], edges: [] })
  const [name, setName] = useState('New Workflow')
  const [aiPrompt, setAiPrompt] = useState('')
  const [generating, setGenerating] = useState(false)
  const [selectedNode, setSelectedNode] = useState<WorkflowNode | null>(null)
  const navigate = useNavigate()

  const addNode = (type: WorkflowNode['type'], label: string) => {
    const newNode: WorkflowNode = {
      id: `${type}-${Date.now()}`,
      type,
      label,
      position: { x: Math.random() * 300, y: Math.random() * 300 },
    }
    setGraph((current) => ({ ...current, nodes: [...current.nodes, newNode] }))
  }

  const handleGenerate = async () => {
    if (!aiPrompt.trim()) return
    setGenerating(true)
    try {
      const generated = await aiApi.generateWorkflow(aiPrompt)
      setGraph(generated)
      setSelectedNode(null)
    } catch (err) {
      alert(getErrorMessage(err, 'Generation failed'))
    } finally {
      setGenerating(false)
    }
  }

  const handleSave = async () => {
    try {
      await workflowApi.create(name, '', JSON.stringify(graph))
      alert('Workflow saved')
      navigate('/workflows')
    } catch (err) {
      alert(getErrorMessage(err, 'Save failed'))
    }
  }

  const handleNodeUpdate = (updatedNode: WorkflowNode) => {
    setGraph((current) => ({
      ...current,
      nodes: current.nodes.map((n) => (n.id === updatedNode.id ? updatedNode : n)),
    }))
    setSelectedNode(updatedNode)
  }

  const handleNodeClick = (nodeId: string) => {
    const node = graph.nodes.find((n) => n.id === nodeId)
    setSelectedNode(node ?? null)
  }

  return (
    <div style={{ display: 'flex', height: 'calc(100vh - 64px)' }}>
      <div style={{ width: 250, padding: 20, borderRight: '1px solid #ccc', overflowY: 'auto' }}>
        <h3>Workflow Editor</h3>
        <input
          type="text"
          value={name}
          onChange={(e) => setName(e.target.value)}
          style={{ width: '100%', marginBottom: 20, padding: 5 }}
        />

        <h4>Generate from AI</h4>
        <textarea
          value={aiPrompt}
          onChange={(e) => setAiPrompt(e.target.value)}
          placeholder="Describe your workflow..."
          style={{ width: '100%', height: 60, marginBottom: 10, padding: 5 }}
        />
        <button
          onClick={handleGenerate}
          disabled={generating}
          style={{ width: '100%', marginBottom: 20, padding: 8 }}
        >
          {generating ? 'Generating...' : 'Generate'}
        </button>

        <h4>Add Node Manually</h4>
        {nodeTemplates.map((t) => (
          <button
            key={t.type}
            onClick={() => addNode(t.type, t.label)}
            style={{ display: 'block', width: '100%', margin: '5px 0', padding: 8 }}
          >
            {t.label}
          </button>
        ))}
        <button onClick={handleSave} style={{ width: '100%', marginTop: 20, padding: 10 }}>
          Save
        </button>
      </div>
      <div style={{ flex: 1 }}>
        <WorkflowCanvas initialGraph={graph} onGraphChange={setGraph} onNodeClick={handleNodeClick} />
      </div>
      <div style={{ width: 300, padding: 20, borderLeft: '1px solid #ccc', overflowY: 'auto' }}>
        <NodePropertiesPanel node={selectedNode} onUpdate={handleNodeUpdate} />
      </div>
    </div>
  )
}
