// Updated from Grafana k6 Studio (2.1.3) script

import { group, check } from "k6";
import http from "k6/http";
import { Counter } from "k6/metrics";

const rateLimited429 = new Counter("rate_limited_429");

export const options = {
    summaryTrendStats: [
        "avg",
        "min",
        "med",
        "max",
        "p(90)",
        "p(95)",
        "p(99)",
    ],
    scenarios: {
        rps_100_cap_50_vus: {
            executor: "constant-arrival-rate",
            rate: 120, // ~100 iterations/s (~200 HTTP requests/s across both endpoints)
            timeUnit: "1s",
            duration: "2m",
            preAllocatedVUs: 20,
            maxVUs: 50,
        },
    },
    thresholds: {
        http_req_duration: ["p(95)<500", "p(99)<1000"],
        // Confirm at least some 429s occurred when testing rate limiting:
        // rate_limited_429: ["count>0"],
        // Optional: only use strict failure rate when NOT expecting 429s,
        // or set a higher threshold while intentionally triggering 429s:
        http_req_failed: ["rate<0.95"],
    },
};

function recordResponse(resp, endpointLabel) {
    if (resp.status === 429) {
        rateLimited429.add(1, { endpoint: endpointLabel });
    }

    //check(resp, {
      //  "status is 200 or 429": (r) => r.status === 200 || r.status === 429,
    //});
}

export default function () {
    const params = {
        headers: {
            accept: `text/html,application/xhtml+xml,application/xml;q=0.9,image/jxl,image/avif,image/webp,image/apng,*/*;q=0.8,application/signed-exchange;v=b3;q=0.7`,
        },
        cookies: {},
    };

    group("GET /user/images", function () {
        const url = http.url`https://photography-web-backend-183236936603.europe-west1.run.app/user/images`;
        const resp = http.request("GET", url, null, params);
        recordResponse(resp, "/user/images");
    });

    group("GET /user/images/1", function () {
        const url = http.url`https://photography-web-backend-183236936603.europe-west1.run.app/user/images/1`;
        const resp = http.request("GET", url, null, params);
        recordResponse(resp, "/user/images/1");
    });
}