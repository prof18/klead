![Attackers are logging in via stolen OAuth tokens rather than breaking in. Discover how non-human identities and vendor credentials shaped 2026's cyber breaches.](https://www.spiceworks.com/wp-content/uploads/sites/3/2026/12/2026-breaches.jpg?w=711)

*(Credits: akinbostanci/Getty)*

When [Klue was breached in June](https://klue.com/blog/an-update-on-recent-klue-security-incident "Opens a new window"), nobody guessed a password or tricked an employee. The attackers used a credential the company had created to prototype an integration, then abandoned — and never switched off. From there they harvested [OAuth](https://www.spiceworks.com/security/why-password-resets-wont-save-you-from-oauth-consent-phishing/) tokens and reached customer data at 195 organizations.

In similar fashion, in October, a vendor credential at [ConnectWise Cloud Backup](https://www.huntress.com/blog/vendor-credential-enables-unauthorized-access "Opens a new window") was used against Microsoft 365 tenants, with unauthorized sign-ins confirmed in 162 tenants as of Oct 16.

These attacks weren’t unique to 2026. In August 2025, Salesloft reported 700 compromised tokens through its integration with the chatbot Drift.

READ MORE: [What happens when cyber insurance stops covering modern ransomware risks?](https://www.spiceworks.com/security/what-happens-when-your-cyber-insurance-stops-covering-you/)

The common thread in these intrusions isn’t sophistication; it’s standing access nobody owned.

## The most-breached sector isn’t the one that hurts most

In its [Data Breach Outlook 2026](https://www.kroll.com/en/publications/cyber/data-breach-outlook-2026 "Opens a new window") report, the advisory firm Kroll examined the cases it handled between June 2025 and June 2026. Finance was among the most breached sectors, accounting for 20% of cases, tied with professional services. But the picture changes when we look at the number of people affected: 60% of all individuals impacted in Kroll’s cases were affected by a breach at a technology company.

After we asked how Kroll calculated its figures, it shared the full report with Spiceworks. Kroll defines a third-party breach broadly as “a security breach at an outside organization that a business relies on, such as a vendor, contractor, or service provider, which affects or may affect that business’s data or operations.”

Looking at individuals instead of sectors, Kroll found that 69% were caught in a third-party breach—and of those, 79% were in the technology sector, compared with 9% in finance, 6% in insurance, and 5% in healthcare.

“A stolen credential or remote connection belonging to a vendor can look like legitimate activity,” Eric Strom, Kroll’s global head of threat intelligence, writes in the report, “which is how one compromised supplier can open the door to many customers.”

The scale lands hardest on companies that never touched the vulnerable system. When the Japanese newsletter vendor [ARARA](https://teleport.jp/dataiscity/en/feature-breach-wave-2026/ "Opens a new window") was breached, roughly 380 client companies had to disclose. Video game giant Sega, a government office, and the city of Osaka all had to notify people whose data they had handed over.

READ MORE: [Microsoft wants you to rent a PC instead of buying one](https://www.spiceworks.com/it-hardware/microsoft-wants-you-to-rent-a-pc-instead-of-buying-one/)

## Attackers are logging in, not breaking in

Kroll’s July 2026 incident response work found that valid accounts were the most common way attackers entered networks, accounting for 31% of cases. Phishing links followed at 20%, and external remote services at 16%. Strom’s line for it is blunt: “Attackers are logging in rather than breaking in.”

That’s why these run for days. Mathew Woodyard, director of Okta Threat Intelligence, told Spiceworks via email why the alerts don’t fire.

“Most identity alerting was historically built around people,” he said. “It looks for things like impossible travel, failed MFA prompts or a login from an untrusted device. Integration traffic doesn’t look like that. It’s supposed to be automated, it runs on a schedule from cloud infrastructure, and it never sees an MFA prompt.”

“A stolen OAuth token or client secret reaches the API already authorized, with scopes someone approved months or years ago. Unless something about the request is out of place, it looks like the integration is doing its job.”

Which leaves MFA, conditional access, and sign-in alerts with nothing to act on. The [Cloud Security Alliance](https://labs.cloudsecurityalliance.org/research/csa-research-note-shinyhunters-oauth-saas-abuse-20260716-csa/ "Opens a new window") found that standard sign-in monitoring flagged none of the Salesloft, Gainsight, or Klue incidents because the queries arrived through connected app sessions that were already authorized, not as new logins. Attribution across the campaign remains contested.

## What a small team can actually do

Woodyard’s answer is less about technology than ownership. “The gap is less about OAuth itself and more about whether anyone is managing the security posture of the apps holding those tokens.”

The gap is common. In CSA’s 2025-26 survey of 420 security professionals, 58% said they struggle to enforce least-privilege access across their SaaS integrations, and 46% said they lack adequate visibility into non-human identities such as OAuth-connected applications.

Start with what attackers go for: email, collaboration tools, your CRM. Many platforms export a list of connected apps and OAuth grants natively. Look for apps with broad read/write scopes, or none used in 90 days. Give every app you keep a named owner, and remove the ones nobody claims.

Then rehearse the bad day. “Find out now where token revocation lives in each app and who has permission to use it,” Woodyard said. “Resetting user passwords won’t stop an attacker holding a valid token. You have to revoke the token itself, and an incident is a bad time to learn how.”

There’s also a control most teams haven’t used: restricting tokens to the IP ranges the vendor publishes. “Both Drift and Gainsight had published theirs before they were breached,” he said, and Salesforce lets customers restrict connected-app access by IP. Once an integration has a predictable footprint, a token arriving from a new address stands out.

Kroll’s advice points the same way: lock down vendor and remote-access accounts, keep logs that let you reconstruct what happened, and agree notification terms with suppliers before an incident rather than after one.

## Where this goes in 2027

Non-human identities accounted for [roughly a third of the identity breaches](https://startwithidentity.com/reports/identity-breach-report-2026/ "Opens a new window") analyzed for 2025-26, up from about 15% in 2021-22, and fan-out incidents — one credential reaching many customers — climbed to a fifth of cases.

Now add agents. Every AI assistant wired into your CRM, drive, or mailbox holds exactly this kind of standing access: granted once, reviewed rarely, and useful to anyone who steals it. Kroll’s report notes one open-source browser project that went from 25 security fixes a month in 2025 to 423 in April 2026, 271 of them produced by an AI model — vulnerabilities now found by machines faster than people can fix them.

The insurance market is already asking the right question. As Katherine Keefe, Kroll’s global cyber insurance industry lead, puts it, insurers and policyholders are moving from “could this vendor be breached?” to “how many other relationships does one breach take down with it?”

If there is a single lesson to carry into 2027, it’s that the dangerous credentials are the ones nobody remembers creating. CSA’s guidance is to search specifically for access tied to abandoned pilots, proof-of-concept integrations, and deprecated tools, because those entries are the least likely to appear in a routine access review — and a four-year-old dormant credential is precisely what let the Klue breach happen.

Start there. Put the review on the calendar for the first week of every quarter, and treat every new integration as something a named person has to own. It’s the difference between reading about the next Klue breach and being named in it.
