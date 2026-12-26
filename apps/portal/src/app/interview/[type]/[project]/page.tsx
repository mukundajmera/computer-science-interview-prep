import type { Metadata } from "next";
import { notFound } from "next/navigation";
import {
  getTemplate,
} from "@/components/interview/interview-data";
import { InterviewStepper } from "@/components/interview/InterviewStepper";
import { SolutionReveal } from "@/components/interview/SolutionReveal";
import { listInterviewProblems } from "@/content/interviews";
import { interviewNav } from "@/content/interview-nav";
import { SiblingNav } from "@/components/content/SiblingNav";
import { pageMetadata } from "@/lib/page-metadata";
import { interviewSessionMeta } from "@/lib/route-titles";

interface Props {
  params: { type: string; project: string };
}

export function generateStaticParams() {
  return listInterviewProblems().map((p) => ({
    type: p.type,
    project: p.slug,
  }));
}

export function generateMetadata({ params }: Props): Metadata {
  const problem = listInterviewProblems().find((p) => p.type === params.type && p.slug === params.project);
  if (!problem) return {};
  return pageMetadata(`/interview/${params.type}/${params.project}`, interviewSessionMeta(problem.title, problem.type));
}


export default async function InterviewSessionPage({ params }: Props) {
  const problem = listInterviewProblems().find(
    (p) => p.type === params.type && p.slug === params.project
  );
  if (!problem) notFound();

  const template = getTemplate(problem.type);
  if (!template) notFound();

  const nav = interviewNav(listInterviewProblems(), problem.type, problem.slug);

  return (
    <div data-pagefind-body="">
      <InterviewStepper
        template={template}
        problemTitle={problem.title}
        type={problem.type}
        slug={problem.slug}
        difficulty={problem.difficulty}
      />
      <SolutionReveal
        revealHref={`../../../reveal/solution/${problem.type}/${problem.slug}/`}
      />
      <SiblingNav
        kind="interview"
        prev={nav.prev}
        next={nav.next}
        backHref="/interview"
        backLabel="Interview Mode"
      />
    </div>
  );
}
