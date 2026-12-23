import { useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'
import ReactEChartsCore from 'echarts-for-react/lib/core'
import * as echarts from 'echarts/core'
import { BarChart, LineChart } from 'echarts/charts'
import { GridComponent, TitleComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { getErrorMessage } from '@/api/error'
import { analyticsApi } from '@/api/analytics'
import type { WorkflowSummary } from './types'

echarts.use([BarChart, LineChart, GridComponent, TitleComponent, CanvasRenderer])

export default function DashboardPage() {
  const { workflowId } = useParams<{ workflowId: string }>()
  const [summary, setSummary] = useState<WorkflowSummary | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    if (workflowId) {
      analyticsApi.getWorkflowSummary(workflowId)
        .then((data) => {
          setSummary(data)
          setError('')
        })
        .catch((err) => setError(getErrorMessage(err, 'Failed to load analytics')))
    }
  }, [workflowId])

  if (error) return <div style={{ padding: 20, color: '#ef4444' }}>{error}</div>
  if (!summary) return <div style={{ padding: 20 }}>Loading...</div>

  const barChartOption = {
    title: { text: 'Instance Status' },
    xAxis: { type: 'category', data: ['Completed', 'Failed', 'Running'] },
    yAxis: { type: 'value' },
    series: [{
      data: [
        summary.completedInstances,
        summary.failedInstances,
        summary.totalInstances - summary.completedInstances - summary.failedInstances
      ],
      type: 'bar',
      itemStyle: {
        color: (params: { dataIndex: number }) => {
          const colors = ['#22c55e', '#ef4444', '#3b82f6']
          return colors[params.dataIndex]
        }
      }
    }]
  }

  const lineChartOption = {
    title: { text: 'Avg Completion Time' },
    xAxis: { type: 'category', data: ['Current'] },
    yAxis: { type: 'value', name: 'Seconds' },
    series: [{ data: [summary.avgCompletionTimeSeconds || 0], type: 'line' }]
  }

  return (
    <div style={{ padding: 20 }}>
      <h1>Analytics Dashboard</h1>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: 20, marginBottom: 40 }}>
        <div style={{ padding: 20, background: '#f0f9ff', borderRadius: 8 }}>
          <h3>Total Runs</h3>
          <p style={{ fontSize: 32, margin: 0 }}>{summary.totalInstances}</p>
        </div>
        <div style={{ padding: 20, background: '#f0fdf4', borderRadius: 8 }}>
          <h3>Completed</h3>
          <p style={{ fontSize: 32, margin: 0 }}>{summary.completedInstances}</p>
        </div>
        <div style={{ padding: 20, background: '#fef2f2', borderRadius: 8 }}>
          <h3>SLA Breaches</h3>
          <p style={{ fontSize: 32, margin: 0 }}>{summary.slaBreachCount}</p>
        </div>
        <div style={{ padding: 20, background: '#fefce8', borderRadius: 8 }}>
          <h3>Avg Time</h3>
          <p style={{ fontSize: 32, margin: 0 }}>
            {summary.avgCompletionTimeSeconds ? `${Math.round(summary.avgCompletionTimeSeconds / 60)}m` : 'N/A'}
          </p>
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(2, 1fr)', gap: 20 }}>
        <ReactEChartsCore echarts={echarts} option={barChartOption} style={{ height: 400 }} />
        <ReactEChartsCore echarts={echarts} option={lineChartOption} style={{ height: 400 }} />
      </div>
    </div>
  )
}
