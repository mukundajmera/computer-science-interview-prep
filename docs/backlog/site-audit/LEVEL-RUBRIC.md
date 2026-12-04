# Level rubric

Levels belong to a unit (page or lesson) and come from its content, never from its section. A section can hold all three levels.

| Level | The reader | Signals |
|---|---|---|
| Beginner | Knows basic programming. New to the topic. | One idea per page. No prerequisites inside the site. Defines terms. Small examples. Uses no distributed-systems or concurrency knowledge. |
| Intermediate | Knows the basics. Needs to apply them in an interview. | Combines two or more ideas. Trade-offs. Standard interview problems. Needs named prerequisites. |
| Advanced | Interviewing for senior roles or going deep. | Scale numbers, failure modes, consistency and concurrency issues, several valid designs compared, production detail. |

## How to decide
1. List prerequisites the page assumes. None or only language basics: beginner. One or two site topics: intermediate. Three or more or cross-section: advanced.
2. Check the depth: definition and example (beginner), trade-offs and a worked problem (intermediate), scale, failure and alternatives (advanced).
3. Check interview use: warm-up question, standard question, or senior-level follow-up.
4. Write the level and one reason. If two levels fit, pick the higher one and say why.

## Ordering inside a section
Order by prerequisites first, then by level, then by interview frequency. Alphabetical order is never a reason.

## Cross-section path
Propose one path from zero: core theory, then patterns and LLD, then HLD concepts, then HLD projects, then GenAI and case studies. Mark units that can be skipped by a reader who already knows them.
