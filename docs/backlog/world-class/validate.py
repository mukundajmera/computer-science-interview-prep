#!/usr/bin/env python3
"""Validate the plan's IDs, dependency graph, Markdown parity and scopes."""
import collections
import json
from pathlib import Path
import re


def main():
    root = Path(__file__).resolve().parent
    manifest = json.loads((root / 'tasks.json').read_text(encoding='utf-8'))
    tasks = manifest['tasks']
    assert manifest['plan_only'] is True
    assert len(tasks) == manifest['task_count']
    ids = [t['id'] for t in tasks]
    assert len(ids) == len(set(ids)), 'duplicate IDs'
    numbers = [int(i.split('-')[1]) for i in ids]
    assert numbers == list(range(numbers[0], numbers[0] + len(tasks)))
    positions = {i: n for n, i in enumerate(ids)}
    assert len({t['title'] for t in tasks}) == len(tasks), 'duplicate titles'
    md = '\n'.join(p.read_text(encoding='utf-8') for p in sorted((root / 'tasks').glob('*.md')))
    blocks = dict(re.findall(r'^### (AT-\d+): ([^\n]+)', md, re.MULTILINE))
    assert set(blocks) == set(ids), 'Markdown/JSON ID mismatch'
    for task in tasks:
        i = task['id']
        assert task['status'] == 'PLANNED'
        assert blocks[i] == task['title'], 'title mismatch: ' + i
        assert task['allowed_files'] and task['goal'] and task['acceptance']
        assert len(task['depends_on']) == len(set(task['depends_on']))
        for dep in task['depends_on']:
            assert dep in positions and positions[dep] < positions[i], 'invalid dependency: ' + i
        for path in task['allowed_files']:
            assert not path.startswith('/') and '..' not in Path(path).parts
            assert '...' not in path, 'ambiguous scope: ' + i
    # Every source-wave task must be included by its integration checkpoint.
    checkpoints = [t for t in tasks if t['wave'] == 'W9']
    assert len(checkpoints) == 8
    for cp in checkpoints:
        source = re.search(r'after (W\d+)', cp['title']).group(1)
        required = {t['id'] for t in tasks if t['wave'] == source}
        assert required <= set(cp['depends_on']), 'incomplete checkpoint: ' + cp['id']
    print('backlog: PASS, {} tasks, {} unique IDs, acyclic dependencies, Markdown parity, 8 complete checkpoints'.format(len(tasks), len(ids)))
    for wave, count in sorted(collections.Counter(t['wave'] for t in tasks).items(), key=lambda x: int(x[0][1:])):
        print('{}: {}'.format(wave, count))


if __name__ == '__main__':
    main()
