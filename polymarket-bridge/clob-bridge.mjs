#!/usr/bin/env node
/**
 * Stateless JSON-stdin / JSON-stdout helper for Polymarket CLOB (used from Java).
 * Working directory should be polymarket-bridge/ (node_modules here).
 */
import { readFileSync } from "fs";
import { ClobClient, OrderType, Side, SignatureTypeV2, getContractConfig } from "@polymarket/clob-client-v2";
import { Wallet } from "@ethersproject/wallet";
import { HDNode } from "@ethersproject/hdnode";
import { createPublicClient, createWalletClient, http, formatUnits, parseUnits } from "viem";
import { polygon } from "viem/chains";
import { privateKeyToAccount } from "viem/accounts";

function readStdin() {
  return new Promise((resolve) => {
    const chunks = [];
    process.stdin.on("data", (c) => chunks.push(c));
    process.stdin.on("end", () => resolve(Buffer.concat(chunks).toString("utf8")));
  });
}

function clientL2(req) {
  const host = req.host || "https://clob.polymarket.com";
  const chain = req.chainId || 137;
  const signer = new Wallet(req.privateKey);
  return new ClobClient({
    host,
    chain,
    signer,
    creds: req.creds,
    signatureType: req.signatureType ?? SignatureTypeV2.POLY_GNOSIS_SAFE,
    funderAddress: req.funderAddress,
    useServerTime: true,
  });
}

async function main() {
  const raw = await readStdin();
  const req = JSON.parse(raw);
  const host = req.host || "https://clob.polymarket.com";
  const chain = req.chainId || 137;

  if (req.action === "erc20Approve") {
    const token = String(req.tokenAddress || "").trim();
    const spender = String(req.spender || "").trim();
    const pk = String(req.privateKey || "").trim();
    if (!token || !spender || !pk) {
      throw new Error("erc20Approve: tokenAddress/spender/privateKey required");
    }
    const decimals = Number.isFinite(req.decimals) ? Number(req.decimals) : 6;

    const rpcCandidates = [];
    if (req.rpcUrl) rpcCandidates.push(String(req.rpcUrl).trim());
    rpcCandidates.push("https://polygon-rpc.com");
    rpcCandidates.push("https://rpc.ankr.com/polygon");
    rpcCandidates.push("https://polygon.llamarpc.com");
    rpcCandidates.push("https://polygon-bor.publicnode.com");

    const amount =
      req.amountRaw != null && String(req.amountRaw).trim() !== ""
        ? BigInt(String(req.amountRaw))
        : req.amount != null && String(req.amount).trim() !== ""
          ? parseUnits(String(req.amount), decimals)
          : (2n ** 256n - 1n); // max uint256

    const erc20Abi = [
      {
        type: "function",
        name: "approve",
        stateMutability: "nonpayable",
        inputs: [
          { name: "spender", type: "address" },
          { name: "amount", type: "uint256" },
        ],
        outputs: [{ name: "", type: "bool" }],
      },
    ];

    const account = privateKeyToAccount(pk);
    let usedRpcUrl = "";
    let lastErr = null;
    for (const url of rpcCandidates) {
      if (!url) continue;
      try {
        const transport = http(url);
        const walletClient = createWalletClient({
          account,
          chain: chain === 137 ? polygon : polygon,
          transport,
        });
        const publicClient = createPublicClient({
          chain: chain === 137 ? polygon : polygon,
          transport,
        });
        const hash = await walletClient.writeContract({
          address: token,
          abi: erc20Abi,
          functionName: "approve",
          args: [spender, amount],
        });
        const receipt = await publicClient.waitForTransactionReceipt({ hash });
        usedRpcUrl = url;
        console.log(
          JSON.stringify({
            ok: true,
            txHash: hash,
            status: receipt.status,
            rpcUrl: usedRpcUrl,
            token,
            spender,
            owner: account.address,
            amountRaw: String(amount),
          }),
        );
        return;
      } catch (e) {
        lastErr = e;
      }
    }
    throw new Error(`erc20Approve: all RPC failed (${String(lastErr?.message || lastErr)})`);
  }

  if (req.action === "proxyWalletAddress") {
    const owner = String(req.owner || "").trim();
    if (!owner) {
      throw new Error("proxyWalletAddress: owner required");
    }
    const rpcCandidates = [];
    if (req.rpcUrl) rpcCandidates.push(String(req.rpcUrl).trim());
    rpcCandidates.push("https://polygon-rpc.com");
    rpcCandidates.push("https://rpc.ankr.com/polygon");
    rpcCandidates.push("https://polygon.llamarpc.com");
    rpcCandidates.push("https://polygon-bor.publicnode.com");
    const cfg = getContractConfig(chain);
    const exchangeV2 = cfg.exchangeV2;
    const abi = [
      {
        type: "function",
        name: "getProxyWalletAddress",
        stateMutability: "view",
        inputs: [{ name: "_addr", type: "address" }],
        outputs: [{ name: "", type: "address" }],
      },
    ];
    let lastErr = null;
    for (const url of rpcCandidates) {
      if (!url) continue;
      try {
        const publicClient = createPublicClient({
          chain: chain === 137 ? polygon : polygon,
          transport: http(url),
        });
        const proxy = await publicClient.readContract({
          address: exchangeV2,
          abi,
          functionName: "getProxyWalletAddress",
          args: [owner],
        });
        console.log(
          JSON.stringify({
            ok: true,
            owner,
            proxy: String(proxy).toLowerCase(),
            exchangeV2,
            rpcUrl: url,
          }),
        );
        return;
      } catch (e) {
        lastErr = e;
      }
    }
    throw new Error(`proxyWalletAddress: all RPC failed (${String(lastErr?.message || lastErr)})`);
  }

  if (req.action === "erc20Balance") {
    const token = String(req.tokenAddress || "").trim();
    const owner = String(req.owner || "").trim();
    if (!token || !owner) {
      throw new Error("erc20Balance: tokenAddress/owner required");
    }
    const decimals = Number.isFinite(req.decimals) ? Number(req.decimals) : 6;
    const rpcCandidates = [];
    if (req.rpcUrl) rpcCandidates.push(String(req.rpcUrl).trim());
    rpcCandidates.push("https://polygon-rpc.com");
    rpcCandidates.push("https://rpc.ankr.com/polygon");
    rpcCandidates.push("https://polygon.llamarpc.com");
    rpcCandidates.push("https://polygon-bor.publicnode.com");
    const erc20Abi = [
      {
        type: "function",
        name: "balanceOf",
        stateMutability: "view",
        inputs: [{ name: "account", type: "address" }],
        outputs: [{ name: "", type: "uint256" }],
      },
      {
        type: "function",
        name: "allowance",
        stateMutability: "view",
        inputs: [
          { name: "owner", type: "address" },
          { name: "spender", type: "address" },
        ],
        outputs: [{ name: "", type: "uint256" }],
      },
    ];
    let bal;
    let allowance = null;
    let usedRpcUrl = "";
    let lastErr = null;
    for (const url of rpcCandidates) {
      if (!url) continue;
      try {
        const publicClient = createPublicClient({
          chain: chain === 137 ? polygon : polygon,
          transport: http(url),
        });
        bal = await publicClient.readContract({
          address: token,
          abi: erc20Abi,
          functionName: "balanceOf",
          args: [owner],
        });
        if (req.spender) {
          allowance = await publicClient.readContract({
            address: token,
            abi: erc20Abi,
            functionName: "allowance",
            args: [owner, String(req.spender)],
          });
        }
        usedRpcUrl = url;
        lastErr = null;
        break;
      } catch (e) {
        lastErr = e;
      }
    }
    if (bal == null) {
      throw new Error(`erc20Balance: all RPC failed (${String(lastErr?.message || lastErr)})`);
    }
    console.log(
      JSON.stringify({
        ok: true,
        balanceRaw: String(bal),
        balance: formatUnits(bal, decimals),
        allowanceRaw: allowance != null ? String(allowance) : "",
        allowance: allowance != null ? formatUnits(allowance, decimals) : "",
        token,
        owner,
        spender: req.spender ? String(req.spender) : "",
        rpcUrl: usedRpcUrl,
      }),
    );
    return;
  }

  if (req.action === "contractConfig") {
    const cfg = getContractConfig(chain);
    console.log(
      JSON.stringify({
        ok: true,
        chainId: chain,
        exchange: cfg.exchange,
        exchangeV2: cfg.exchangeV2,
        collateral: cfg.collateral,
        conditionalTokens: cfg.conditionalTokens,
      }),
    );
    return;
  }

  if (req.action === "walletFromMnemonic") {
    const mnemonic = String(req.mnemonic || "").trim().replace(/\s+/g, " ");
    if (!mnemonic) {
      throw new Error("mnemonic is empty");
    }
    const path = String(req.path || "m/44'/60'/0'/0/0").trim();
    const node = HDNode.fromMnemonic(mnemonic).derivePath(path);
    const w = new Wallet(node.privateKey);
    console.log(
      JSON.stringify({
        ok: true,
        address: w.address.toLowerCase(),
        privateKey: node.privateKey,
        path,
      }),
    );
    return;
  }

  if (req.action === "midpoint") {
    const client = new ClobClient({ host, chain });
    const r = await client.getMidpoint(req.tokenId);
    const mid =
      typeof r === "object" && r !== null && "mid" in r ? parseFloat(String(r.mid)) : parseFloat(String(r));
    console.log(JSON.stringify({ ok: true, mid }));
    return;
  }

  if (req.action === "balanceAllowance") {
    const client = clientL2(req);
    const assetType = req.assetType === "CONDITIONAL" ? "CONDITIONAL" : "COLLATERAL";
    const params = { asset_type: assetType };
    if (req.tokenId) params.token_id = String(req.tokenId);
    const r = await client.getBalanceAllowance(params);
    console.log(
      JSON.stringify({
        ok: true,
        balance: r.balance != null ? String(r.balance) : "",
        allowance: r.allowance != null ? String(r.allowance) : "",
      }),
    );
    return;
  }

  if (req.action === "signerAddress") {
    const signer = new Wallet(req.privateKey);
    console.log(JSON.stringify({ ok: true, address: signer.address.toLowerCase() }));
    return;
  }

  if (req.action === "derive") {
    const signer = new Wallet(req.privateKey);
    const client = new ClobClient({
      host,
      chain,
      signer,
      signatureType: req.signatureType ?? SignatureTypeV2.POLY_GNOSIS_SAFE,
      funderAddress: req.funderAddress,
      useServerTime: true,
    });
    const creds = await client.createOrDeriveApiKey(req.nonce ?? 0);
    console.log(
      JSON.stringify({
        ok: true,
        creds: { key: creds.key, secret: creds.secret, passphrase: creds.passphrase },
      }),
    );
    return;
  }

  if (req.action === "postLimit") {
    const client = clientL2(req);
    const side = req.side === "SELL" ? Side.SELL : Side.BUY;
    const userOrder = {
      tokenID: req.tokenId,
      price: req.price,
      size: req.size,
      side,
    };
    const options = {
      tickSize: req.tickSize,
      negRisk: !!req.negRisk,
    };
    const resp = await client.createAndPostOrder(userOrder, options, OrderType.GTC, !!req.postOnly);
    console.log(JSON.stringify({ ok: true, response: resp }));
    return;
  }

  if (req.action === "getOrder") {
    const client = clientL2(req);
    const o = await client.getOrder(req.orderId);
    console.log(JSON.stringify({ ok: true, order: o }));
    return;
  }

  if (req.action === "getOpenOrders") {
    const client = clientL2(req);
    const params = req.params || {};
    const list = await client.getOpenOrders(params, true);
    console.log(JSON.stringify({ ok: true, orders: list }));
    return;
  }

  if (req.action === "cancel") {
    const client = clientL2(req);
    const payload = req.payload || { orderID: req.orderId };
    const r = await client.cancelOrder(payload);
    console.log(JSON.stringify({ ok: true, response: r }));
    return;
  }

  if (req.action === "getTrades") {
    const client = clientL2(req);
    const params = req.params || {};
    const list = await client.getTrades(params, true);
    console.log(JSON.stringify({ ok: true, trades: list }));
    return;
  }

  throw new Error(`Unknown action: ${req.action}`);
}

main().catch((e) => {
  console.log(JSON.stringify({ ok: false, error: String(e?.message || e) }));
  process.exit(1);
});
