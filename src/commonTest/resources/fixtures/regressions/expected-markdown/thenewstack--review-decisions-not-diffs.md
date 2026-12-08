Engineers are losing the turf war over code diffs. Learn how to shift from reviewing AI output line-by-line to defending human judgment.

![Featued image for: Why are we still fighting agents over code review?](https://cdn.thenewstack.io/media/2026/12/ee9cf8d0-patrycja-jadach-avyepwvp5c8-unsplash-1024x683.jpg)

Patrycja Jadach for Unsplash+

Engineers are fighting a turf war with agents, and most of us are defending the wrong territory. The part of the job we hold onto hardest is the part we were never very good at.

I see the friction on almost every team I talk to. Engineers worry that agents are coming for their jobs. Leadership wants AI doing more, engineers push back on how much it should touch, and the argument keeps coming back to the same two questions: who writes the code, and who reviews it.

> “The part of the job we hold onto hardest is the part we were never very good at.”

Those are the wrong things to fight over. The work worth protecting is judgment, and we keep burying it under work agents already handle better than we do.

## Humans were never good at reviewing diffs

Think about how a human reviews a pull request. One person opens one diff view, reads it once, and tries to hold the rest of the system in their head from memory. They don’t see the files that didn’t change. They skim the parts that look familiar and move on.

When someone tells me agents aren’t good at code review, my answer is that neither are we. Reviewing a diff is hard, and the diff is a bad place to do it.

Agents are getting better at exactly the part we struggle with. They can pull context from the whole codebase, run the checks a human would skip, and they keep getting better at [finding bugs](https://thenewstack.io/ai-code-review-pipelines/). Many companies already run AI review on 50% to 80% of their PRs. I wrote about what that leaves for human review in [Kill the code review theater, keep the review](https://thenewstack.io/kill-code-review-theater/).

Defending line-by-line review means defending the one job where we’re losing on merit. Tribal knowledge is still important. That is why companies seek out and retain tenured engineers. We ask for reviews from tenured engineers because they understand trade-offs or remember what broke production last time.

However, those are still the things that aren’t written down, or even if they exist in a postmortem, we forget them over time or don’t reference them. If we read it once, we might not remember every incident.

## Losing the identity

What sits under this turf war is actually an identity crisis. Most of us became engineers because we liked solving problems and building things. We liked holding a messy system in our heads and turning it into something that runs.

I spoke to [Annie Vella on The Hangar DX podcast](https://www.aviator.co/podcast/from-software-engineers-to-agent-managers), and she best described that discomfort in one line: “We’re used to being the creators, not the [managers of creators.](https://thenewstack.io/engineers-become-process-engineers/)“

![](https://www.youtube.com/watch?v=z8JDaltttVQ)

In her recent post on [supervisory engineering work](https://annievella.com/posts/supervisory-engineering-work/), Annie defines the new job as directing AI, evaluating its output, and correcting it when it’s wrong. She also names what that shift costs engineers: “It challenges [the very identity](https://thenewstack.io/ai-engineering-roles-emerging/) they’ve built their careers around.”

> “We’re used to being the creators, not the managers of creators.”

When that identity is gone, engineering stops being fun.

## Give up or become a ‘meat proxy’

Engineers deal with that identity crisis in several ways. Some of them have decided to surrender and become managers of [software factories](https://www.aviator.co/podcast/ray-myers-dark-factory). They build the factory: write a specification, hand it to agents, and wait for the output. It feels like the end of the fight. In practice, they do the same amount of work, just in a boring way. The prototyping, the iterating, and the hours inside the code where you figure out what you actually want — all of that is gone.

In her post, Annie points to studies showing the same pattern in actual factories: operator workload didn’t drop even with full automation, and to Lisanne Bainbridge’s 1983 description of monitoring work as “very boring but very responsible.” That’s a fair description of running a software factory.

The second way is trying to keep the identity by fighting for every line. You don’t trust anything the agent produced, so you read all of it, and you become the ‘meat proxy’ and the bottleneck on your own team. You keep the code and lose the time to think about anything that matters.

## Dancing with agents

But what if we invested in a god harness? By harness I mean the tooling around an engineer: the context, the [checks, the invariants, and the review loop](https://thenewstack.io/ai-code-review-burnout/). A software factory works like a relay race. You hand off the baton and never think about it again. Working with agents in a good harness feels more like a dance. You give control, you take it back, and the skill is knowing which moment calls for which.

> “A software factory works like a relay race. You hand off the baton and never think about it again. Working with agents in a good harness feels more like a dance.”

Annie’s research gives a hard reason to keep taking control back. In the studies she cites, situational awareness dropped as automation increased, and operators were slower to do the task by hand after the system broke down. An engineer who never takes control back loses the mental model they need on the day the agent gets it wrong.

## Review decisions, not diffs.

The part of the job worth keeping is decisions. A decision is any point where the change could have gone another way: where state lives, what happens when a dependency fails, whether to reuse a helper or write a new one.

I made the full case in [How to review AI code without reading the code](https://thenewstack.io/review-decisions-not-code/). The short version: humans shouldn’t have to worry about code correctness anymore. Automated checks and [invariants](https://www.aviator.co/blog/ai-code-review-invariants/) (or your anti-slop register, the standards your team keeps repeating in review, written down once and verified on every change) can make sure the code is correct. [Decisions](https://docs.aviator.co/verify/concepts/decisions) are where human-to-human collaboration happens, and a reviewer who knows them can explain a change without reading every line.

Judgment was always the part of engineering that belonged to us. It’s also the part that makes the work fun.

## Separate the human work from the agent work

Most of the friction comes from tools that can’t tell agents and humans apart.

When someone sends me a pull request today, I don’t know how much thinking went into it. It might be a change they spent a day reasoning through. It might be a Jira ticket they handed to an agent and forwarded straight to review. With no signal, I fall back to reading line by line, because I don’t trust the system. That loss of trust keeps the turf war going.

The fix is separation of identity and responsibility. A change should clearly separate what the agent did from what the human decided. A reviewer who can see that split can follow the author’s thinking and know where to push.

Review comments need the same split. Correctness comments from the AI review and judgment comments from teammates land in the same thread. Authors miss the judgment calls in the noise, or they hand the whole thread to their agent to fix. Either way, we’ve put a wall between author and reviewer by never separating what agents do from what humans do.

That’s how we imagine [Decisions](https://docs.aviator.co/verify/concepts/decisions) working in [Aviator Verify](https://www.aviator.co/verify): Agents check correctness against invariants, and decisions surface for humans to debate.
