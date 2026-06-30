import { DefaultSession } from "next-auth";

declare module "next-auth" {
  interface Session {
    sentinelToken?: string;
    user: {
      id?: string;
    } & DefaultSession["user"];
  }

  interface JWT {
    sentinelToken?: string;
  }
}
