-- Tier 3: Workflow Marketplace
CREATE TABLE workflow_templates (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    description VARCHAR(500),
    category VARCHAR(50),
    graph_json TEXT NOT NULL,
    is_public BOOLEAN NOT NULL DEFAULT true,
    clone_count INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_templates_public_clones ON workflow_templates(is_public, clone_count DESC);
CREATE INDEX idx_templates_category ON workflow_templates(category, is_public);

-- Seed some templates
INSERT INTO workflow_templates (name, description, category, graph_json) VALUES
('Employee Onboarding', 'HR onboarding process with manager approval', 'HR', '{"nodes":[{"id":"start","type":"start","label":"Start"},{"id":"submit","type":"task","label":"Submit Request"},{"id":"manager","type":"approval","label":"Manager Approval"},{"id":"it","type":"task","label":"IT Provisioning"},{"id":"end","type":"end","label":"Complete"}],"edges":[{"source":"start","target":"submit"},{"source":"submit","target":"manager"},{"source":"manager","target":"it","condition":"approved"},{"source":"it","target":"end"}]}'),
('Purchase Request', 'Approval workflow for purchase requests', 'Finance', '{"nodes":[{"id":"start","type":"start","label":"Start"},{"id":"submit","type":"task","label":"Submit Request"},{"id":"approve","type":"approval","label":"Approval"},{"id":"purchase","type":"task","label":"Purchase"},{"id":"end","type":"end","label":"Complete"}],"edges":[{"source":"start","target":"submit"},{"source":"submit","target":"approve"},{"source":"approve","target":"purchase","condition":"approved"},{"source":"purchase","target":"end"}]}'),
('IT Support Ticket', 'IT support ticket resolution workflow', 'IT', '{"nodes":[{"id":"start","type":"start","label":"Start"},{"id":"triage","type":"task","label":"Triage"},{"id":"assign","type":"task","label":"Assign"},{"id":"resolve","type":"task","label":"Resolve"},{"id":"end","type":"end","label":"Complete"}],"edges":[{"source":"start","target":"triage"},{"source":"triage","target":"assign"},{"source":"assign","target":"resolve"},{"source":"resolve","target":"end"}]}');
