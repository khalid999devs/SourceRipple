import { useState } from 'react';
import { Minus, Plus } from 'lucide-react';

interface FaqItem {
  id: string;
  question: string;
  answer: string;
}

const FAQ_ITEMS: FaqItem[] = [
  {
    id: 'watches',
    question: 'What counts as a watch?',
    answer:
      'One URL in one project. When two projects watch the same page, we fetch it once and count two watches.',
  },
  {
    id: 'frequency',
    question: 'How often are pages checked?',
    answer:
      'Checks run on schedules you choose: as fast as every 15 minutes, or daily. Each watch sets its own interval.',
  },
  {
    id: 'javascript',
    question: 'Does it work on JavaScript-heavy pages?',
    answer:
      'We fetch static HTML and RSS feeds directly. For client-rendered pages, we capture the rendered DOM without executing untrusted scripts.',
  },
  {
    id: 'ai',
    question: 'Do you use AI to find changes?',
    answer:
      'No paid AI required. Changes are detected with structural HTML extraction, section hashing and standard text diffing. AI comes in only if you connect your own agents over MCP.',
  },
  {
    id: 'data',
    question: 'What data do you store?',
    answer:
      'We store the extracted sections, change diffs, and your dependency mappings. We never store private credentials or data from outside the URLs you watch.',
  },
  {
    id: 'free',
    question: 'Is it free to use?',
    answer:
      'SourceRipple is free and open source under the Apache-2.0 license. You can run it yourself or use our public preview instance.',
  },
];

export function FaqAccordion() {
  const [openId, setOpenId] = useState<string | null>('watches');

  function toggle(id: string) {
    setOpenId((prev) => (prev === id ? null : id));
  }

  return (
    <div className="faq">
      {FAQ_ITEMS.map((item) => {
        const isOpen = openId === item.id;
        return (
          <div key={item.id} className="faq-item">
            <button
              type="button"
              className="faq-q"
              aria-expanded={isOpen}
              onClick={() => toggle(item.id)}
            >
              {item.question}
              {isOpen ? (
                <Minus className="lucide" aria-hidden="true" />
              ) : (
                <Plus className="lucide" aria-hidden="true" />
              )}
            </button>
            {isOpen && <p className="faq-a">{item.answer}</p>}
          </div>
        );
      })}
    </div>
  );
}

export function FaqSection() {
  return (
    <section className="m-section">
      <div className="m-wrap duo">
        <div>
          <h2 className="m-h2">Questions</h2>
          <p className="m-text">
            Something else?{' '}
            <a
              href="https://github.com/khalid999devs/SourceRipple/issues"
              target="_blank"
              rel="noreferrer"
              className="link"
            >
              Ask on GitHub
            </a>
            .
          </p>
        </div>
        <FaqAccordion />
      </div>
    </section>
  );
}
